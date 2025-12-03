package site.eello.sph.auth.service;

import lombok.extern.slf4j.Slf4j;
import site.eello.sph.auth.model.JsonWebToken;
import site.eello.sph.infra.aws.cognito.CognitoService;
import site.eello.sph.infra.aws.cognito.CognitoOAuthToken;

@Slf4j
public class CognitoAuthService implements AuthService {

    private final CognitoService cognitoService = new CognitoService();

    @Override
    public JsonWebToken getJwt(String authCode) {
        log.info("getJwt called");

        if (authCode == null) {
            log.warn("authCode is null");
            throw new IllegalArgumentException("authCode cannot be null");
        }
        log.debug("Exchanging authCode for Cognito tokens");

        try {
            CognitoOAuthToken cognitoOAuthToken = cognitoService.exchangeCodeForToken(authCode);
            log.debug("Cognito token received: accessToken length={}, refreshToken length={}",
                    cognitoOAuthToken.getAccessToken().length(),
                    cognitoOAuthToken.getRefreshToken() != null ? cognitoOAuthToken.getRefreshToken().length() : 0);

            JsonWebToken jwt = JsonWebToken.builder()
                    .accessToken(cognitoOAuthToken.getAccessToken())
                    .refreshToken(cognitoOAuthToken.getRefreshToken())
                    .tokenType(cognitoOAuthToken.getTokenType())
                    .expiresIn(cognitoOAuthToken.getExpiresIn())
                    .build();

            log.info("getJwt completed successfully");
            return jwt;
        } catch (Exception e) {
            log.error("Error while getting JWT from Cognito", e);
            throw e;
        }
    }

    @Override
    public JsonWebToken refreshAccessToken(String refreshToken) {
        log.info("refreshAccessToken called");

        if (refreshToken == null) {
            log.warn("refreshToken is null");
            throw new IllegalArgumentException("refreshToken cannot be null");
        }

        log.debug("Refreshing access token with Cognito");
        try {
            CognitoOAuthToken cognitoOAuthToken = cognitoService.refreshAccessToken(refreshToken);
            log.debug("Cognito token refreshed: accessToken length={}",
                    cognitoOAuthToken.getAccessToken().length());

            JsonWebToken jwt = JsonWebToken.builder()
                    .accessToken(cognitoOAuthToken.getAccessToken())
                    .tokenType(cognitoOAuthToken.getTokenType())
                    .expiresIn(cognitoOAuthToken.getExpiresIn())
                    .build();

            log.info("refreshAccessToken completed successfully");
            return jwt;
        } catch (Exception e) {
            log.error("Error while refreshing JWT from Cognito", e);
            throw e;
        }
    }
}