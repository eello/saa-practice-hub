import base64
import json
import logging
import os
import traceback
import urllib.parse
import urllib.request

# ===== Logger 설정 =====
logger = logging.getLogger()
logger.setLevel(logging.INFO)

# ===== 환경 변수 =====
COGNITO_DOMAIN = os.environ["COGNITO_DOMAIN"]
CLIENT_ID = os.environ["COGNITO_CLIENT_ID"]
SCOPE = os.environ.get("COGNITO_SCOPE", "openid email")


def lambda_handler(event, context):
    logger.info({"event": "lambda_start"})

    try:
        # 요청 파싱
        if event.get("isBase64Encoded"):
            body_str = base64.b64decode(event["body"]).decode("utf-8")
        else:
            body_str = event.get("body", "")
        body = json.loads(body_str or "{}")
        grant_type = body.get("grant_type")

        logger.info({"event": "body_parsed", "grant_type": grant_type})

        # 공통 설정
        token_url = f"https://{COGNITO_DOMAIN}/oauth2/token"
        headers = {"Content-Type": "application/x-www-form-urlencoded"}

        # ============= grant_type 분기 =============

        if grant_type == "authorization_code":
            code = body.get("code")
            redirect_uri = body.get("redirect_uri")
            if not code or not redirect_uri:
                return _response(400, {"error": "Missing code or redirect_uri"})

            params = {
                "grant_type": "authorization_code",
                "code": code,
                "redirect_uri": redirect_uri,
                "client_id": CLIENT_ID,
            }
            logger.info({"event": "auth_code_flow", "redirect_uri": redirect_uri})

        elif grant_type == "refresh_token":
            # ✅ 1️⃣ 요청 body에서 refresh_token 확인
            refresh_token = body.get("refresh_token")

            # ✅ 2️⃣ body에 없으면 쿠키에서 읽기
            if not refresh_token:
                cookies = event.get("headers", {}).get("cookie") or event.get(
                    "headers", {}
                ).get("Cookie")
                if cookies:
                    for part in cookies.split(";"):
                        name, _, value = part.strip().partition("=")
                        if name == "refresh_token":
                            refresh_token = value
                            break
                logger.info(
                    {"event": "refresh_token_from_cookie", "found": bool(refresh_token)}
                )

            if not refresh_token:
                return _response(
                    400, {"error": "Missing refresh_token (none in body or cookie)"}
                )

            params = {
                "grant_type": "refresh_token",
                "refresh_token": refresh_token,
                "client_id": CLIENT_ID,
                "scope": SCOPE,
            }
            logger.info({"event": "refresh_token_flow", "scope": SCOPE})

        else:
            return _response(400, {"error": f"Unsupported grant_type: {grant_type}"})

        # 요청 전송
        data = urllib.parse.urlencode(params).encode("utf-8")
        req = urllib.request.Request(token_url, data=data, headers=headers)
        with urllib.request.urlopen(req) as resp:
            resp_body = resp.read().decode("utf-8")
            status_code = resp.getcode()

        token_response = json.loads(resp_body)

        # authorization_code 플로우일 때만 쿠키 저장
        set_cookie = None
        if grant_type == "authorization_code" and "refresh_token" in token_response:
            refresh_token_value = token_response.pop("refresh_token")
            set_cookie = (
                f"refresh_token={refresh_token_value}; "
                f"Domain=.eello.site; "
                f"Path=/; "
                f"HttpOnly; "
                f"Secure; "
                f"SameSite=None; "
                f"Max-Age=2592000"
            )
            logger.info({"event": "set_cookie_created"})

        return _response(status_code, token_response, set_cookie=set_cookie)

    except Exception as e:
        logger.error(
            {"event": "exception", "error": str(e), "trace": traceback.format_exc()}
        )
        return _response(500, {"error": str(e)})


def _response(status, body_dict, set_cookie=None):
    """공통 응답 포맷 (CORS + Cookie)"""
    headers = {
        "Content-Type": "application/json",
        "Access-Control-Allow-Origin": "https://saa.eello.site",
        "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
        "Access-Control-Allow-Headers": "Content-Type,Authorization",
        "Access-Control-Allow-Credentials": "true",
    }

    if set_cookie:
        headers["Set-Cookie"] = set_cookie
        logger.info({"event": "cookie_attached", "cookie_len": len(set_cookie)})

    logger.info({"event": "lambda_response", "status": status})
    return {
        "statusCode": status,
        "headers": headers,
        "body": json.dumps(body_dict),
    }
