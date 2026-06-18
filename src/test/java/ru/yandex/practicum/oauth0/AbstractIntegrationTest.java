package ru.yandex.practicum.oauth0;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import ru.yandex.practicum.oauth0.common.OAuthConstants;
import ru.yandex.practicum.oauth0.common.config.AuthProperties;
import ru.yandex.practicum.oauth0.common.jwt.JwtCodec;
import ru.yandex.practicum.oauth0.common.revocation.RevocationStore;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public abstract class AbstractIntegrationTest {

    @Autowired
    protected TestRestTemplate rest;

    @Autowired
    protected JwtCodec jwtCodec;

    @Autowired
    protected AuthProperties authProperties;

    @Autowired
    protected RevocationStore revocationStore;

    @LocalServerPort
    protected int port;

    protected String url(String path) {
        return "http://localhost:" + port + path;
    }

    protected HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    protected HttpHeaders bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    protected HttpHeaders basicAuth(String clientId, String clientSecret) {
        HttpHeaders headers = new HttpHeaders();
        String credentials = Base64.getEncoder()
                .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
        headers.set(HttpHeaders.AUTHORIZATION, "Basic " + credentials);
        return headers;
    }

    protected String mintAccessToken(String subject, String clientId, Collection<String> scopes,
                                     Instant issuedAt, Instant expiresAt) {
        Map<String, Object> claims = buildBaseClaims(subject, OAuthConstants.ACCESS_TOKEN_AUDIENCE, issuedAt, expiresAt);
        if (clientId != null) {
            claims.put("client_id", clientId);
        }
        claims.put("scope", String.join(" ", scopes));
        return jwtCodec.createSignedToken(OAuthConstants.ACCESS_TOKEN_HEADER_TYPE, claims);
    }

    protected String mintRefreshToken(String subject, String clientId, String familyId, Instant issuedAt, Instant expiresAt) {
        Map<String, Object> claims = buildBaseClaims(subject, OAuthConstants.REFRESH_TOKEN_AUDIENCE, issuedAt, expiresAt);
        claims.put("family_id", familyId);
        if (clientId != null) {
            claims.put("client_id", clientId);
        }
        return jwtCodec.createSignedToken(OAuthConstants.REFRESH_TOKEN_HEADER_TYPE, claims);
    }

    private Map<String, Object> buildBaseClaims(String subject, String audience, Instant issuedAt, Instant expiresAt) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", authProperties.getTokenIssuer());
        claims.put("sub", subject);
        claims.put("aud", audience);
        claims.put("iat", issuedAt.getEpochSecond());
        claims.put("exp", expiresAt.getEpochSecond());
        claims.put("jti", UUID.randomUUID().toString());
        return claims;
    }
}
