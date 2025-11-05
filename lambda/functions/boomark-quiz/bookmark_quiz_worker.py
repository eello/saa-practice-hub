"""Lambda worker that toggles bookmark state for a user/question pair."""

from __future__ import annotations

import json
import logging
from typing import Any, Dict, Optional, Tuple

import boto3
import pymysql

logger = logging.getLogger()
logger.setLevel(logging.INFO)

ssm = boto3.client("ssm")

RESPONSE_HEADERS = {
    "Content-Type": "application/json",
    "Access-Control-Allow-Origin": "*",
}


def get_param(name: str) -> str:
    return ssm.get_parameter(Name=name, WithDecryption=True)["Parameter"]["Value"]


def extract_payload(event: Dict[str, Any]) -> Tuple[Optional[str], Optional[int], Optional[int]]:
    if not event:
        return None, None, None

    email = event.get("email")
    user_id = safe_int(event.get("user_id") or event.get("userId"))
    question_id = safe_int(event.get("quiz_id") or event.get("question_id"))

    if email and user_id is not None and question_id is not None:
        return email, user_id, question_id

    body = event.get("body")
    if body:
        try:
            payload = json.loads(body)
            if isinstance(payload, dict):
                email = email or payload.get("email")
                if user_id is None:
                    user_id = safe_int(payload.get("user_id") or payload.get("userId"))
                if question_id is None:
                    question_id = safe_int(
                        payload.get("quiz_id") or payload.get("question_id")
                    )
        except json.JSONDecodeError:
            pass

    return email, user_id, question_id


def safe_int(value: Any) -> Optional[int]:
    try:
        return int(value)
    except (TypeError, ValueError):
        return None


def connect_db():
    return pymysql.connect(
        host=get_param("/rds/db_host"),
        user=get_param("/rds/db_user"),
        password=get_param("/rds/db_password"),
        database=get_param("/rds/db_name"),
        connect_timeout=5,
        cursorclass=pymysql.cursors.DictCursor,
        autocommit=False,
    )


def lambda_handler(event, context):
    email, user_id, question_id = extract_payload(event or {})

    if email:
        email = email.strip().lower()

    if not email:
        return {
            "statusCode": 400,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "email is required"}),
        }

    if question_id is None or question_id < 1:
        return {
            "statusCode": 400,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "question_id is required"}),
        }

    if user_id is None or user_id < 1:
        return {
            "statusCode": 400,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "user_id is required"}),
        }

    connection = None
    try:
        connection = connect_db()
    except Exception as exc:
        logger.exception("Failed to connect to database")
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps(
                {"message": "Failed to connect to database", "detail": str(exc)}
            ),
        }

    try:
        with connection.cursor() as cursor:
            cursor.execute(
                "SELECT 1 FROM question WHERE id = %s",
                (question_id,),
            )
            question_exists = cursor.fetchone()
            if not question_exists:
                connection.rollback()
                return {
                    "statusCode": 404,
                    "headers": RESPONSE_HEADERS,
                    "body": json.dumps(
                        {
                            "message": "Question not found",
                            "question_id": question_id,
                        }
                    ),
                }

            cursor.execute(
                "SELECT id, email FROM quiz_user WHERE id = %s",
                (user_id,),
            )
            user_row = cursor.fetchone()
            if not user_row:
                connection.rollback()
                return {
                    "statusCode": 404,
                    "headers": RESPONSE_HEADERS,
                    "body": json.dumps(
                        {
                            "message": "User not found",
                            "email": email,
                            "user_id": user_id,
                        }
                    ),
                }

            if email and user_row.get("email") and user_row["email"].lower() != email:
                connection.rollback()
                return {
                    "statusCode": 403,
                    "headers": RESPONSE_HEADERS,
                    "body": json.dumps(
                        {
                            "message": "Email mismatch for provided user_id",
                            "email": email,
                            "user_id": user_id,
                        }
                    ),
                }

            user_id = user_row["id"]

            cursor.execute(
                "SELECT id FROM bookmark WHERE user_id = %s AND question_id = %s",
                (user_id, question_id),
            )
            bookmark_row = cursor.fetchone()

            if bookmark_row:
                cursor.execute(
                    "DELETE FROM bookmark WHERE id = %s",
                    (bookmark_row["id"],),
                )
                status = "removed"
            else:
                cursor.execute(
                    "INSERT INTO bookmark (user_id, question_id) VALUES (%s, %s)",
                    (user_id, question_id),
                )
                status = "added"

        connection.commit()

        return {
            "statusCode": 200,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps(
                {
                    "status": status,
                    "question_id": question_id,
                    "email": email,
                    "user_id": user_id,
                }
            ),
        }
    except pymysql.err.IntegrityError as exc:
        logger.exception("Integrity error while toggling bookmark")
        if connection:
            connection.rollback()
        return {
            "statusCode": 409,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "Bookmark conflict", "detail": str(exc)}),
        }
    except Exception as exc:
        logger.exception("Unhandled error while toggling bookmark")
        if connection:
            connection.rollback()
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "Unhandled error", "detail": str(exc)}),
        }
    finally:
        if connection:
            connection.close()
