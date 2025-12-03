package site.eello.sph.util;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;

import java.util.HashMap;
import java.util.Map;

public class CookieUtil {

    public static Map<String, String> getCookie(APIGatewayProxyRequestEvent request) {
        String cookieHeader = request.getHeaders().get("Cookie"); // HTTP/1.1
        if (cookieHeader == null) { // HTTP/2 (헤더 이름을 소문자로 표준화)
            cookieHeader = request.getHeaders().get("cookie");
        }

        Map<String, String> cookieMap = new HashMap<>();

        if (cookieHeader != null) {
            String[] cookies = cookieHeader.split(";");
            for (String cookie : cookies) {
                String[] parts = cookie.trim().split("=", 2);
                if (parts.length == 2) {
                    String key = parts[0].trim();
                    String value = parts[1].trim();
                    cookieMap.put(key, value);
                }
            }
        }

        return cookieMap;
    }

    public static String buildSetCookieHeader(Map<String, String> cookie) {
        StringBuilder cookieValue = new StringBuilder();
        for (Map.Entry<String, String> entry : cookie.entrySet()) {
            String elem;

            if (entry.getValue() != null) {
                elem = "%s=%s".formatted(entry.getKey(), entry.getValue());
            } else {
                elem = entry.getKey();
            }

            cookieValue.append(elem).append("; ");
        }

        return cookieValue.toString();
    }
}
