package site.eello.sph.util;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

import static site.eello.sph.util.Headers.*;

@Slf4j
public class CorsHeaderUtil {

    public static Map<String, String> buildCorsHeader(APIGatewayProxyRequestEvent request) {
        return buildCorsHeader(request, null);
    }

    public static Map<String, String> buildCorsHeader(APIGatewayProxyRequestEvent request, String contentType) {
        if (contentType == null) {
            contentType = "application/json";
        }

        Map<String, String> headers = new HashMap<>();

        String defaultOrigin = AppEnv.PROD.equals(AppEnv.value)
                ? "https://saa.eello.site"
                : "https://localhost:5173";
        headers.put(ACCESS_CONTROL_ALLOW_ORIGIN, request.getHeaders().getOrDefault("Origin", defaultOrigin));

        String requestMethod = request.getHeaders().getOrDefault("Access-Control-Request-Method", request.getHttpMethod());
        headers.put(ACCESS_CONTROL_ALLOW_METHODS, "%s, OPTIONS".formatted(requestMethod));

        headers.put(ACCESS_CONTROL_ALLOW_HEADERS, "Content-Type, Authorization, X-Requested-With");
        headers.put(ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
        headers.put(CONTENT_TYPE, contentType);

        log.info("Cors Headers: {}", headers);

        return headers;
    }
}
