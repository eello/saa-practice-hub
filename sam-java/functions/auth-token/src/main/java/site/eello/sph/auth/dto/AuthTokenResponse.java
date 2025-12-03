package site.eello.sph.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import site.eello.sph.auth.model.JsonWebToken;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthTokenResponse {

    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Integer expiresIn;

    public static AuthTokenResponse from(JsonWebToken jsonWebToken) {
        AuthTokenResponse authTokenResponse = new AuthTokenResponse();
        authTokenResponse.accessToken = jsonWebToken.getAccessToken();
        authTokenResponse.refreshToken = jsonWebToken.getRefreshToken();
        authTokenResponse.tokenType = jsonWebToken.getTokenType();
        authTokenResponse.expiresIn = jsonWebToken.getExpiresIn();
        return authTokenResponse;
    }
}
