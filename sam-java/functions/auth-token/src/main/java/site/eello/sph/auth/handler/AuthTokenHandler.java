package site.eello.sph.auth.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import site.eello.sph.auth.dto.AuthTokenRequest;
import site.eello.sph.auth.dto.AuthTokenResponse;
import site.eello.sph.auth.model.JsonWebToken;
import site.eello.sph.auth.service.AuthService;
import site.eello.sph.auth.service.CognitoAuthService;
import site.eello.sph.util.CookieUtil;
import site.eello.sph.util.CorsHeaderUtil;
import site.eello.sph.util.Headers;
import site.eello.sph.util.ObjectMapperUtil;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
public class AuthTokenHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final ObjectMapper objectMapper;
    private final AuthService authService;

    public AuthTokenHandler() {
        this.objectMapper = ObjectMapperUtil.getObjectMapper();
        this.authService = new CognitoAuthService();
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent apiGatewayProxyRequestEvent, Context context) {
        String jsonBody = apiGatewayProxyRequestEvent.getBody();
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        Map<String, String> headers = CorsHeaderUtil.buildCorsHeader(apiGatewayProxyRequestEvent);
        response.withHeaders(headers);

        try {
            AuthTokenRequest authTokenRequest = objectMapper.readValue(jsonBody, AuthTokenRequest.class);

            JsonWebToken jwt;
            if ("authorization_code".equals(authTokenRequest.getGrantType())) {
                jwt = authService.getJwt(authTokenRequest.getCode());

                Map<String, String> cookie = new LinkedHashMap<>();
                cookie.put("refresh_token", jwt.getRefreshToken());
                cookie.put("Path", "/");
                cookie.put("HttpOnly", null);
                cookie.put("Secure", null);
                cookie.put("SameSite", "None");
                cookie.put("Domain", "eello.site");

                headers.put(Headers.SET_COOKIE, CookieUtil.buildSetCookieHeader(cookie));
            } else if ("refresh_token".equals(authTokenRequest.getGrantType())) {
                Map<String, String> cookies = CookieUtil.getCookie(apiGatewayProxyRequestEvent);

                log.info("Request Cookies: {}", cookies);

                jwt = authService.refreshAccessToken(cookies.get("refresh_token"));
            } else {
                throw new IllegalArgumentException("Unsupported grant type: " + authTokenRequest.getGrantType());
            }

            AuthTokenResponse tokenResponse = AuthTokenResponse.from(jwt);

            response.withStatusCode(200)
                    .withBody(objectMapper.writeValueAsString(tokenResponse));

        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        } catch (Exception e) {
            response.withStatusCode(500)
                    .withBody(e.getMessage());
        }

        return response;
    }
}
