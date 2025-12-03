package site.eello.sph.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthTokenRequest {

    @JsonProperty("grant_type")
    private String grantType;

    private String code;
}
