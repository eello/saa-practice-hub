"""Get user information and bookmark list from database."""

from __future__ import annotations

import json
import logging
from typing import Any, Dict

import boto3

logger = logging.getLogger()
logger.setLevel(logging.INFO)

lambda_client = boto3.client("lambda")

RESPONSE_HEADERS = {
    "Content-Type": "application/json",
    "Access-Control-Allow-Origin": "*",
}


def extract_access_token(event: Dict[str, Any]) -> str | None:
    headers = event.get("headers") or {}
    if not isinstance(headers, dict):
        return None
    auth_header = headers.get("Authorization") or headers.get("authorization")
    if not auth_header:
        return None
    parts = auth_header.strip().split(" ", 1)
    if len(parts) == 2:
        return parts[1]
    return parts[0]


def lambda_handler(event, context):
    access_token = extract_access_token(event or {})
    if not access_token:
        return {
            "statusCode": 401,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "Authorization header is required"}),
        }

    try:
        payload = {"access_token": access_token}
        response = lambda_client.invoke(
            FunctionName="getUserInfoFromCognito",
            InvocationType="RequestResponse",
            Payload=json.dumps(payload),
        )
        raw_body = response["Payload"].read()
        if isinstance(raw_body, (bytes, bytearray)):
            raw_text = raw_body.decode("utf-8")
        else:
            raw_text = raw_body

        try:
            inner_payload = json.loads(raw_text)
        except json.JSONDecodeError as decode_error:
            logger.exception(
                "Failed to decode response from getUserInfoFromCognito: %s", raw_text
            )
            return {
                "statusCode": 500,
                "headers": RESPONSE_HEADERS,
                "body": json.dumps(
                    {
                        "message": "Invalid JSON returned from user info provider",
                        "detail": str(decode_error),
                    }
                ),
            }
    except Exception as exc:
        logger.exception("Failed to invoke Cognito user info lambda")
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps(
                {"message": "Failed to retrieve user info", "detail": str(exc)}
            ),
        }

    user_info = None
    if isinstance(inner_payload, dict) and "statusCode" in inner_payload:
        status_code = inner_payload.get("statusCode", 500)
        if status_code != 200:
            body = inner_payload.get("body")
            return {
                "statusCode": 401,
                "headers": RESPONSE_HEADERS,
                "body": (
                    body
                    if isinstance(body, str)
                    else json.dumps({"message": "Unauthorized"})
                ),
            }

        inner_body = inner_payload.get("body")
        if isinstance(inner_body, str):
            try:
                user_info = json.loads(inner_body)
            except json.JSONDecodeError:
                logger.exception(
                    "Invalid JSON in body from getUserInfoFromCognito: %s", inner_body
                )
                return {
                    "statusCode": 500,
                    "headers": RESPONSE_HEADERS,
                    "body": json.dumps(
                        {"message": "Invalid response from user info provider"}
                    ),
                }
        else:
            user_info = inner_body
    else:
        user_info = inner_payload

    if not isinstance(user_info, dict):
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "Malformed user info response"}),
        }

    email = user_info.get("email")
    if not email:
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps({"message": "User email missing from Cognito response"}),
        }

    email = email.strip().lower()

    try:
        db_response = lambda_client.invoke(
            FunctionName="getUserInfoFromDB",
            InvocationType="RequestResponse",
            Payload=json.dumps({"email": email}),
        )
        db_raw_body = db_response["Payload"].read()
        db_text = (
            db_raw_body.decode("utf-8")
            if isinstance(db_raw_body, (bytes, bytearray))
            else db_raw_body
        )
        try:
            db_payload = json.loads(db_text)
        except json.JSONDecodeError as decode_error:
            logger.exception("Invalid JSON from getUserInfoFromDb: %s", db_text)
            return {
                "statusCode": 500,
                "headers": RESPONSE_HEADERS,
                "body": json.dumps(
                    {
                        "message": "Invalid response from database provider",
                        "detail": str(decode_error),
                    }
                ),
            }
    except Exception as exc:
        logger.exception("Failed to invoke getUserInfoFromDb lambda")
        return {
            "statusCode": 500,
            "headers": RESPONSE_HEADERS,
            "body": json.dumps(
                {"message": "Failed to retrieve user info", "detail": str(exc)}
            ),
        }

    status_code = db_payload.get("statusCode", 500)
    body = db_payload.get("body")
    if status_code != 200:
        return {
            "statusCode": status_code,
            "headers": RESPONSE_HEADERS,
            "body": body if isinstance(body, str) else json.dumps(body),
        }

    response_body = json.loads(body) if isinstance(body, str) else body

    return {
        "statusCode": 200,
        "headers": RESPONSE_HEADERS,
        "body": json.dumps(response_body, ensure_ascii=False),
    }
