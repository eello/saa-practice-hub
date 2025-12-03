package site.eello.sph.infra.aws.cognito;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Slf4j
public class CognitoService {

    private static final String COGNITO_APP_CLIENT_ID = System.getenv("COGNITO_APP_CLIENT_ID");
    private static final String COGNITO_DOMAIN = System.getenv("COGNITO_DOMAIN");
    private static final String COGNITO_REDIRECT_URI = System.getenv("COGNITO_REDIRECT_URI");

    private final CognitoIdentityProviderClient idpClient = CognitoIdentityProviderClient.create();
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, String> getUserInfo(String accessToken) {
        long startTime = System.currentTimeMillis();
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("accessToken cannot be null or empty");
        }

        GetUserRequest getUserRequest = GetUserRequest.builder()
                .accessToken(accessToken)
                .build();

        try {
            GetUserResponse getUserResponse = idpClient.getUser(getUserRequest);

            String email = getUserResponse.userAttributes().stream()
                    .filter(attr -> attr.name().equals("email"))
                    .findFirst()
                    .map(AttributeType::value)
                    .orElseThrow(() -> new IllegalStateException("email must not be null"));

            log.info("getUserInfo executed in {} ms", System.currentTimeMillis() - startTime);
            return Map.of("email", email);
        } catch (UserNotFoundException e) {
            log.error("User not found", e);
            log.info("getUserInfo failed in {} ms", System.currentTimeMillis() - startTime);
            throw e;
        }
    }

    public CognitoOAuthToken exchangeCodeForToken(String authorizationCode) {
        long startTime = System.currentTimeMillis();
        log.info("exchangeCodeForToken started");

        String tokenEndpoint = COGNITO_DOMAIN + "/oauth2/token";
        // Request Body 생성
        String requestBody = String.format(
                "grant_type=authorization_code&client_id=%s&code=%s&redirect_uri=%s",
                URLEncoder.encode(COGNITO_APP_CLIENT_ID, StandardCharsets.UTF_8),
                URLEncoder.encode(authorizationCode, StandardCharsets.UTF_8),
                URLEncoder.encode(COGNITO_REDIRECT_URI, StandardCharsets.UTF_8)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(tokenEndpoint))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("Token exchange failed: " + response.body());
            }

            JsonNode json = objectMapper.readTree(response.body());
            CognitoOAuthToken token = CognitoOAuthToken.builder()
                    .accessToken(json.get("access_token").asText())
                    .refreshToken(json.get("refresh_token").asText())
                    .expiresIn(json.get("expires_in").asInt())
                    .tokenType(json.get("token_type").asText())
                    .build();
            long elapsed = System.currentTimeMillis() - startTime;
            log.info("exchangeCodeForToken completed in {} ms", elapsed);

            return token;

        } catch (IOException | InterruptedException e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("exchangeCodeForToken failed in {} ms", elapsed, e);
            throw new RuntimeException("Token exchange failed", e);
        }
    }

    public CognitoOAuthToken refreshAccessToken(String refreshToken) {
        long startTime = System.currentTimeMillis();
        log.info("refreshAccessToken started with refreshToken hash {}", refreshToken != null ? refreshToken.hashCode() : null);
        try {
            GetTokensFromRefreshTokenResponse tokensFromRefreshToken = idpClient.getTokensFromRefreshToken(r -> r.clientId(COGNITO_APP_CLIENT_ID)
                    .refreshToken(refreshToken)
                    .build());

            AuthenticationResultType authenticationResult = tokensFromRefreshToken.authenticationResult();

            long elapsed = System.currentTimeMillis() - startTime;
            log.info("refreshAccessToken completed in {} ms", elapsed);

            return CognitoOAuthToken.builder()
                    .accessToken(authenticationResult.accessToken())
                    .tokenType(authenticationResult.tokenType())
                    .expiresIn(authenticationResult.expiresIn())
                    .build();
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("refreshAccessToken failed in {} ms", elapsed, e);
            throw e;
        }
    }


}
