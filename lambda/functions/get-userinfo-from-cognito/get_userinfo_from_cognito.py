import json

import boto3


def lambda_handler(event, context):
    access_token = event.get("access_token")

    if not access_token:
        return {"statusCode": 400, "body": json.dumps({"message": "access_token is required"})}

    cognito = boto3.client("cognito-idp", region_name="ap-northeast-2")

    try:
        user = cognito.get_user(AccessToken=access_token)
        email = None
        for attr in user.get("UserAttributes", []):
            if attr.get("Name") == "email":
                email = attr.get("Value")
                break

        if not email:
            return {"statusCode": 500, "body": json.dumps({"message": "Email not found in Cognito user"})}

        return {"statusCode": 200, "body": json.dumps({"email": email})}
    except cognito.exceptions.NotAuthorizedException:
        return {"statusCode": 401, "body": json.dumps({"message": "Invalid or expired token"})}
    except Exception as exc:
        return {"statusCode": 500, "body": json.dumps({"message": "Failed to fetch user info", "detail": str(exc)})}
