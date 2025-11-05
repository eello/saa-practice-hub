import json

import boto3


def lambda_handler(event, context):
    path_params = (event or {}).get("pathParameters") or {}
    quiz_id_raw = path_params.get("question_id")

    if quiz_id_raw is None:
        return {
            "statusCode": 400,
            "body": json.dumps({"message": "question_id is required"}),
        }

    try:
        quiz_id = int(quiz_id_raw)
    except (TypeError, ValueError):
        return {
            "statusCode": 400,
            "body": json.dumps({"message": "question_id must be an integer"}),
        }

    email = None
    user_id = None
    body = event.get("body") if isinstance(event, dict) else None
    if body:
        try:
            payload = json.loads(body)
            if isinstance(payload, dict):
                email = payload.get("email")
                user_id = payload.get("user_id")
        except json.JSONDecodeError:
            return {
                "statusCode": 400,
                "body": json.dumps({"message": "Request body must be valid JSON"}),
            }

    if not email:
        return {
            "statusCode": 400,
            "body": json.dumps({"message": "email is required"}),
        }

    try:
        user_id = int(user_id)
    except (TypeError, ValueError):
        return {
            "statusCode": 400,
            "body": json.dumps({"message": "user_id must be provided as integer"}),
        }

    payload = {"email": email, "user_id": user_id, "quiz_id": quiz_id}

    lambda_client = boto3.client("lambda")
    response = lambda_client.invoke(
        FunctionName="bookmarkQuizWorker",
        InvocationType="RequestResponse",
        Payload=json.dumps(payload),
    )

    return json.loads(response["Payload"].read())
