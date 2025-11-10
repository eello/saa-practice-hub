import json
import time
from decimal import Decimal

import boto3
from boto3.dynamodb.conditions import Key

# 전역 리소스 초기화
dynamodb = boto3.resource("dynamodb")
s3 = boto3.client("s3")


# Decimal → float 변환
def convert_decimal(obj):
    if isinstance(obj, list):
        return [convert_decimal(i) for i in obj]
    elif isinstance(obj, dict):
        return {k: convert_decimal(v) for k, v in obj.items()}
    elif isinstance(obj, Decimal):
        return float(obj)
    return obj


def lambda_handler(event, context):
    start_total = time.time()
    print("🚀 Lambda started")

    # === 0. 입력값 검증 ===
    path_params = event.get("pathParameters", {})
    if not path_params or "quiz_id" not in path_params:
        print("❌ quiz_id is missing in pathParameters")
        return {
            "statusCode": 400,
            "headers": {
                "Access-Control-Allow-Origin": "*",
                "Access-Control-Allow-Methods": "GET, OPTIONS",
                "Access-Control-Allow-Headers": "Content-Type",
            },
            "body": json.dumps({"message": "quiz_id path parameter is required"}),
        }

    quiz_id = int(path_params["quiz_id"])
    print(f"🎯 Received quiz_id: {quiz_id}")

    # === 1. DynamoDB 조회 ===
    table = dynamodb.Table("sph-quiz")
    start_dynamo_query = time.time()
    response = table.get_item(Key={"version": "saa-c03", "quizId": quiz_id})
    end_dynamo_query = time.time()
    print(f"🕒 DynamoDB get_item: {end_dynamo_query - start_dynamo_query:.3f} sec")

    if "Item" not in response:
        print(f"⚠️ quiz_id {quiz_id} not found")
        return {
            "statusCode": 404,
            "headers": {
                "Access-Control-Allow-Origin": "*",
                "Access-Control-Allow-Methods": "GET, OPTIONS",
                "Access-Control-Allow-Headers": "Content-Type",
            },
            "body": json.dumps({"message": f"quiz_id {quiz_id} not found"}),
        }

    item = response["Item"]
    bucket = item["bucket"]
    key = item["key"]
    print(f"✅ Found S3 path: s3://{bucket}/{key}")

    # === 2. S3 객체 가져오기 ===
    start_s3 = time.time()
    s3_object = s3.get_object(Bucket=bucket, Key=key)
    file_content = s3_object["Body"].read().decode("utf-8")
    end_s3 = time.time()
    print(f"🕒 S3 get_object: {end_s3 - start_s3:.3f} sec")

    # === 3. JSON 파싱 ===
    start_json = time.time()
    json_data = json.loads(file_content)
    if isinstance(json_data, str):
        json_data = json.loads(json_data)
    end_json = time.time()
    print(f"🕒 JSON decode: {end_json - start_json:.3f} sec")

    # === 4. 가장 마지막 quizId 조회 ===
    start_latest = time.time()
    latest_item = table.query(
        KeyConditionExpression=Key("version").eq("saa-c03"),
        ScanIndexForward=False,  # 내림차순
        Limit=1,
    )
    latest_quiz_id = (
        int(latest_item["Items"][0]["quizId"]) if latest_item["Items"] else None
    )
    end_latest = time.time()
    print(f"🕒 DynamoDB get latest quizId: {end_latest - start_latest:.3f} sec")

    # === 5. 응답 구성 ===
    response_body = {**json_data, "total_question_count": latest_quiz_id}

    response_body = convert_decimal(response_body)

    end_total = time.time()
    print(f"✅ Total execution time: {end_total - start_total:.3f} sec")

    return {
        "statusCode": 200,
        "headers": {
            "Access-Control-Allow-Origin": "*",
            "Access-Control-Allow-Methods": "GET, OPTIONS",
            "Access-Control-Allow-Headers": "Content-Type",
        },
        "body": json.dumps(response_body, ensure_ascii=False),
    }
