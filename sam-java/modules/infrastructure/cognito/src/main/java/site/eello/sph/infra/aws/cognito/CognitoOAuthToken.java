package site.eello.sph.infra.aws.cognito;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CognitoOAuthToken {

    private String accessToken;
    private String refreshToken;
    private Integer expiresIn;
    private String tokenType;
}
