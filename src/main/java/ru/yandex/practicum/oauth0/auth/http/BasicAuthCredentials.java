package ru.yandex.practicum.oauth0.auth.http;

import ru.yandex.practicum.oauth0.auth.exception.OAuthException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public record BasicAuthCredentials(String clientId, String clientSecret) {

    public static BasicAuthCredentials extractFromHeader(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.regionMatches(true, 0, "Basic ", 0, 6)) {
            throw OAuthException.clientAuthenticationFailed();
        }

        String decodedCredentials;
        try {
            byte[] rawBytes = Base64.getDecoder().decode(authorizationHeader.substring(6).trim());
            decodedCredentials = new String(rawBytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw OAuthException.clientAuthenticationFailed();
        }

        int colonPosition = decodedCredentials.indexOf(':');
        if (colonPosition < 0) {
            throw OAuthException.clientAuthenticationFailed();
        }

        String clientId = decodedCredentials.substring(0, colonPosition);
        String clientSecret = decodedCredentials.substring(colonPosition + 1);

        return new BasicAuthCredentials(clientId, clientSecret);
    }
}
