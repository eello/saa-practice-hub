package site.eello.sph.auth.service;

import site.eello.sph.auth.model.JsonWebToken;

public interface AuthService {

    // authCode 로 Cognito 에서 액세스, 리프레시 토큰 발급
    JsonWebToken getJwt(String authCode);

    // 액세스 토큰 재발급
    JsonWebToken refreshAccessToken(String refreshToken);
}
