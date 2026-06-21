package ru.yandex.practicum.oauth0.common.jwt;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Getter
@RequiredArgsConstructor
public class DecodedJwt {

    private final String signatureAlgorithm;
    private final String tokenType;
    private final Map<String, Object> claimSet;

    public String getClaimAsString(String claimName) {
        Object value = claimSet.get(claimName);
        return value != null ? String.valueOf(value) : null;
    }

    public Instant getClaimAsInstant(String claimName) {
        Object value = claimSet.get(claimName);
        if (value == null) {
            return null;
        }
        return Instant.ofEpochSecond(((Number) value).longValue());
    }

    public String getIssuer() {
        return getClaimAsString("iss");
    }

    public String getSubject() {
        return getClaimAsString("sub");
    }

    public String getTokenIdentifier() {
        return getClaimAsString("jti");
    }

    public String getClientIdentifier() {
        return getClaimAsString("client_id");
    }

    public String getFamilyIdentifier() {
        return getClaimAsString("family_id");
    }

    public Instant getIssuedAtTime() {
        return getClaimAsInstant("iat");
    }

    public Instant getExpirationTime() {
        return getClaimAsInstant("exp");
    }

    @SuppressWarnings("unchecked")
    public List<String> getAudienceList() {
        Object value = claimSet.get("aud");
        if (value == null) {
            return Collections.emptyList();
        }
        if (value instanceof List) {
            return (List<String>) value;
        }
        if (value instanceof String) {
            return List.of((String) value);
        }
        return Collections.emptyList();
    }

    public List<String> getScopeList() {
        String scopeValue = getClaimAsString("scope");
        if (scopeValue == null || scopeValue.isBlank()) {
            return Collections.emptyList();
        }
        String[] splitScopes = scopeValue.trim().split("\\s+");
        List<String> result = new ArrayList<>();
        for (String scope : splitScopes) {
            if (!scope.isEmpty()) {
                result.add(scope);
            }
        }
        return result;
    }

    public boolean hasScope(String scopeToCheck) {
        return getScopeList().contains(scopeToCheck);
    }
}
