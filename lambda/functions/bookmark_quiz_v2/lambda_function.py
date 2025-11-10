import json
import time

import boto3
from boto3.dynamodb.conditions import Key

dynamodb = boto3.resource("dynamodb")
table = dynamodb.Table("sph-bookmark")


# === 공통 응답 함수 ===
def respond(status_code, body):
    return {
        "statusCode": status_code,
        "headers": {
            "Access-Control-Allow-Origin": "*",
            "Access-Control-Allow-Methods": "POST, OPTIONS",
            "Access-Control-Allow-Headers": "Content-Type",
        },
        "body": json.dumps(body),
    }


def lambda_handler(event, context):
    start_total = time.time()
    print("🚀 Bookmark toggle Lambda started")

    # === 0. Path parameter 확인 ===
    path_params = event.get("pathParameters", {})
    if not path_params or "quiz_id" not in path_params:
        return respond(400, {"message": "quiz_id path parameter is required"})

    try:
        quiz_id = int(path_params["quiz_id"])
    except ValueError:
        return respond(400, {"message": "quiz_id must be a number"})

    # === 1. Body 확인 ===
    if "body" not in event:
        return respond(400, {"message": "Request body is missing"})

    try:
        body = json.loads(event["body"])
    except json.JSONDecodeError:
        return respond(400, {"message": "Invalid JSON body"})

    user_email = body.get("email")
    if not user_email:
        return respond(400, {"message": "email field is required in body"})

    print(f"📧 user_email: {user_email}, 🎯 quiz_id: {quiz_id}")

    # === 2. 기존 북마크 확인 ===
    start_dynamo = time.time()
    try:
        existing_item = table.get_item(Key={"userEmail": user_email, "quizId": quiz_id})
    except Exception as e:
        print("❌ DynamoDB get_item failed:", str(e))
        return respond(500, {"message": "Failed to access DynamoDB"})
    end_dynamo = time.time()
    print(f"🕒 DynamoDB get_item: {end_dynamo - start_dynamo:.3f} sec")

    # === 3. 토글 동작 ===
    start_toggle = time.time()
    try:
        if "Item" in existing_item:
            # 이미 존재하면 삭제 → 북마크 취소
            table.delete_item(Key={"userEmail": user_email, "quizId": quiz_id})
            action = "removed"
            print(f"🗑️ Bookmark removed for quiz_id {quiz_id}")
        else:
            # 존재하지 않으면 추가 → 북마크 추가
            table.put_item(
                Item={
                    "userEmail": user_email,
                    "quizId": quiz_id,
                    "createdAt": int(time.time()),
                }
            )
            action = "added"
            print(f"✅ Bookmark added for quiz_id {quiz_id}")
    except Exception as e:
        print("❌ DynamoDB toggle failed:", str(e))
        return respond(500, {"message": "Failed to toggle bookmark"})
    end_toggle = time.time()
    print(f"🕒 DynamoDB toggle operation: {end_toggle - start_toggle:.3f} sec")

    end_total = time.time()
    print(f"✅ Total execution time: {end_total - start_total:.3f} sec")

    # === 4. 응답에 status 필드 추가 ===
    return respond(
        200,
        {
            "message": f"Bookmark {action} for quiz_id {quiz_id}",
            "quiz_id": quiz_id,
            "status": action,
        },
    )
