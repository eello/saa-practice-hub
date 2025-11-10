import json
import logging
import time
from decimal import Decimal
from typing import Any, Dict

import boto3
from boto3.dynamodb.conditions import Key

logger = logging.getLogger()
logger.setLevel(logging.INFO)

lambda_client = boto3.client("lambda")
dynamodb = boto3.resource("dynamodb")
bookmark_table = dynamodb.Table("sph-bookmark")

RESPONSE_HEADERS = {
    "Content-Type": "application/json",
    "Access-Control-Allow-Origin": "*",
}


def respond(status_code: int, body: dict) -> dict:
    """Return HTTP response with CORS headers and Decimal serialization."""

    def decimal_default(obj):
        if isinstance(obj, Decimal):
            if obj % 1 == 0:
                return int(obj)
            return float(obj)
        raise TypeError(f"Object of type {type(obj).__name__} is not JSON serializable")

    return {
        "statusCode": status_code,
        "headers": RESPONSE_HEADERS,
        "body": json.dumps(body, default=decimal_default),
    }


def extract_access_token(event: Dict[str, Any]) -> str | None:
    headers = event.get("headers") or {}
    if not isinstance(headers, dict):
        return None
    auth_header = headers.get("Authorization") or headers.get("authorization")
    if not auth_header:
        return None
    parts = auth_header.strip().split(" ", 1)
    return parts[1] if len(parts) == 2 else parts[0]


def get_user_info(access_token: str) -> dict:
    payload = {"access_token": access_token}
    start_invoke = time.time()
    response = lambda_client.invoke(
        FunctionName="getUserInfoFromCognito",
        InvocationType="RequestResponse",
        Payload=json.dumps(payload),
    )
    duration = time.time() - start_invoke
    logger.info(f"Lambda invoke duration: {duration:.3f} sec")

    raw_body = response["Payload"].read()
    if isinstance(raw_body, (bytes, bytearray)):
        raw_body = raw_body.decode("utf-8")

    inner_payload = json.loads(raw_body)
    if isinstance(inner_payload, dict) and "statusCode" in inner_payload:
        if inner_payload.get("statusCode") != 200:
            body = inner_payload.get("body")
            raise PermissionError(body if isinstance(body, str) else "Unauthorized")
        inner_body = inner_payload.get("body")
        if isinstance(inner_body, str):
            return json.loads(inner_body)
        return inner_body
    return inner_payload


def get_bookmarked_question_ids(email: str) -> list[int]:
    start_query = time.time()
    response = bookmark_table.query(
        KeyConditionExpression=Key("userEmail").eq(email),
        ScanIndexForward=True,
    )
    duration = time.time() - start_query
    logger.info(f"DynamoDB query duration: {duration:.3f} sec")
    items = response.get("Items", [])
    return [item["quizId"] for item in items]


def lambda_handler(event, context):
    start_total = time.time()
    try:
        access_token = extract_access_token(event)
        if not access_token:
            return respond(401, {"message": "Authorization header is required"})

        logger.info("Access token extracted")

        user_info = get_user_info(access_token)
        email = user_info.get("email")
        if not email:
            return respond(500, {"message": "User email missing from Cognito response"})
        email = email.strip().lower()
        logger.info(f"User email: {email}")

        bookmarked_question_ids = get_bookmarked_question_ids(email)

        # 예시로 id 필드 추가
        response_payload = {
            "id": 1,  # DynamoDB Number -> Decimal도 자동 변환됨
            "email": email,
            "bookmarked_question_ids": bookmarked_question_ids,
            "count": len(bookmarked_question_ids),
        }

        end_total = time.time()
        logger.info(f"Total Lambda execution time: {end_total - start_total:.3f} sec")

        return respond(200, response_payload)

    except PermissionError as e:
        return respond(401, {"message": str(e)})
    except Exception as e:
        logger.exception("Unexpected error in Lambda handler")
        return respond(500, {"message": "Internal server error", "detail": str(e)})
