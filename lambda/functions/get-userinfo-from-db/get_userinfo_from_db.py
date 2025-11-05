"""Lambda to ensure user exists in DB and return their bookmark list."""

from __future__ import annotations

import json
import logging
from typing import Any, Dict, Optional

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


def lambda_handler(event: Dict[str, Any], context):
    email = event.get("email")
    if not email:
        return {
            "statusCode": 400,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "email is required"}),
        }

    email = email.strip().lower()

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
                "SELECT id FROM quiz_user WHERE email = %s",
                (email,),
            )
            user_row = cursor.fetchone()

            if user_row:
                user_id = user_row["id"]
                created = False
            else:
                cursor.execute(
                    "INSERT INTO quiz_user (email) VALUES (%s)",
                    (email,),
                )
                user_id = cursor.lastrowid
                created = True

            cursor.execute(
                "SELECT question_id FROM bookmark WHERE user_id = %s ORDER BY question_id",
                (user_id,),
            )
            bookmark_rows = cursor.fetchall()

        connection.commit()

        bookmarked_question_ids = [row["question_id"] for row in bookmark_rows]

        return {
            "statusCode": 200,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps(
                {
                    "id": user_id,
                    "email": email,
                    "bookmarked_question_ids": bookmarked_question_ids,
                    "created": created,
                },
                ensure_ascii=False,
            ),
        }
    except pymysql.err.IntegrityError as exc:
        if connection:
            connection.rollback()
        logger.exception("Integrity error while processing user info")
        return {
            "statusCode": 409,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "Database conflict", "detail": str(exc)}),
        }
    except Exception as exc:
        if connection:
            connection.rollback()
        logger.exception("Unhandled error while retrieving user info")
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "Unhandled error", "detail": str(exc)}),
        }
    finally:
        if connection:
            connection.close()
