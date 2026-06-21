package ru.yandex.practicum.oauth0.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.oauth0.auth.dto.GrantFlow;
import ru.yandex.practicum.oauth0.auth.dto.TokenInspectionResponse;
import ru.yandex.practicum.oauth0.auth.dto.TokenDeliveryResponse;
import ru.yandex.practicum.oauth0.auth.dto.UserCredentialsRequest;
import ru.yandex.practicum.oauth0.auth.exception.OAuthException;
import ru.yandex.practicum.oauth0.auth.http.BasicAuthCredentials;
import ru.yandex.practicum.oauth0.auth.model.Client;
import ru.yandex.practicum.oauth0.auth.model.RefreshToken;
import ru.yandex.practicum.oauth0.auth.model.User;
import ru.yandex.practicum.oauth0.common.OAuthConstants;
import ru.yandex.practicum.oauth0.common.config.AuthProperties;
import ru.yandex.practicum.oauth0.common.jwt.DecodedJwt;
import ru.yandex.practicum.oauth0.common.jwt.JwtCodec;
import ru.yandex.practicum.oauth0.common.jwt.JwtException;
import ru.yandex.practicum.oauth0.common.revocation.RevocationStore;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtCodec jwtCodec;
    private final AuthProperties authProperties;
    private final UserService userService;
    private final ClientService clientService;
    private final RefreshTokenService refreshTokenService;
    private final RevocationStore revocationStore;

    @Transactional
    public TokenDeliveryResponse processPasswordGrant(String username, String password) {
        User authenticatedUser = userService.authenticate(username, password);
        Set<String> userScopes = userService.extractScopesFromUser(authenticatedUser);
        String subjectIdentifier = buildSubject(authenticatedUser);
        Instant currentTime = Instant.now();

        String accessToken = generateAccessToken(subjectIdentifier, null, userScopes, currentTime);
        String refreshToken = generateRefreshToken(
                authenticatedUser.getId(),
                null,
                UUID.randomUUID().toString(),
                subjectIdentifier,
                currentTime
        );

        log.info("Password grant completed for user '{}' (subject={}, scopes={})",
                username, subjectIdentifier, userScopes);

        return buildTokenResponse(accessToken, refreshToken);
    }

    @Transactional
    public TokenDeliveryResponse processClientCredentialsGrant(String clientId, String clientSecret) {
        Client validClient = clientService.authenticate(clientId, clientSecret);
        Set<String> clientScopes = clientService.resolveScopesForClient(validClient.getId());
        Instant currentTime = Instant.now();

        String accessToken = generateAccessToken(
                validClient.getId(),
                validClient.getId(),
                clientScopes,
                currentTime
        );

        log.info("Client credentials grant completed for client '{}' (scopes={})",
                clientId, clientScopes);

        return buildTokenResponse(accessToken, null);
    }

    @Transactional
    public TokenDeliveryResponse processRefreshGrant(String refreshTokenValue) {
        DecodedJwt decodedRefresh = decodeAndValidateRefreshToken(refreshTokenValue);

        RefreshToken storedRefresh = refreshTokenService.lookupToken(decodedRefresh.getTokenIdentifier())
                .orElseThrow(() -> OAuthException.invalidRefreshGrant("Refresh token not found in storage"));

        validateRefreshTokenState(storedRefresh);

        refreshTokenService.rotateToken(storedRefresh);

        User tokenOwner = userService.getUserById(storedRefresh.getUserId());
        Set<String> ownerScopes = userService.extractScopesFromUser(tokenOwner);
        String subjectIdentifier = buildSubject(tokenOwner);
        Instant currentTime = Instant.now();

        String newAccessToken = generateAccessToken(
                subjectIdentifier,
                storedRefresh.getClientId(),
                ownerScopes,
                currentTime
        );

        String newRefreshToken = generateRefreshToken(
                tokenOwner.getId(),
                storedRefresh.getClientId(),
                storedRefresh.getFamilyId(),
                subjectIdentifier,
                currentTime
        );

        log.info("Refresh token rotated for subject={}, family={}",
                subjectIdentifier, storedRefresh.getFamilyId());

        return buildTokenResponse(newAccessToken, newRefreshToken);
    }

    @Transactional
    public void processRevocation(String clientId, String clientSecret, String tokenToRevoke) {
        clientService.authenticate(clientId, clientSecret);

        DecodedJwt parsedToken;
        try {
            parsedToken = jwtCodec.validateAndDecode(tokenToRevoke);
        } catch (JwtException e) {
            log.info("Revocation called with invalid token, treating as no-op: {}", e.getReason());
            return;
        }

        Instant expiration = parsedToken.getExpirationTime() != null
                ? parsedToken.getExpirationTime()
                : Instant.now();

        revocationStore.addToRevocationList(parsedToken.getTokenIdentifier(), expiration);
        log.info("Token revoked: jti={}, requested by client='{}'", parsedToken.getTokenIdentifier(), clientId);
    }

    @Transactional(readOnly = true)
    public TokenInspectionResponse processIntrospection(String clientId, String clientSecret, String tokenToInspect) {
        clientService.authenticate(clientId, clientSecret);

        DecodedJwt validatedToken;
        try {
            validatedToken = jwtCodec.validateAndDecode(tokenToInspect);
            jwtCodec.verifyTokenTimeWindow(validatedToken);
        } catch (JwtException e) {
            log.info("Introspection: token is invalid ({})", e.getReason());
            return TokenInspectionResponse.createInactive();
        }

        if (revocationStore.isTokenRevoked(validatedToken.getTokenIdentifier())) {
            return TokenInspectionResponse.createInactive();
        }

        if (OAuthConstants.REFRESH_TOKEN_HEADER_TYPE.equals(validatedToken.getTokenType())) {
            boolean refreshUsable = refreshTokenService.lookupToken(validatedToken.getTokenIdentifier())
                    .map(token -> !token.isRotated())
                    .orElse(false);

            if (!refreshUsable) {
                return TokenInspectionResponse.createInactive();
            }
        }

        return TokenInspectionResponse.builder()
                .active(true)
                .scope(validatedToken.getScopeList().isEmpty() ? null : String.join(" ", validatedToken.getScopeList()))
                .clientId(validatedToken.getClientIdentifier())
                .sub(validatedToken.getSubject())
                .tokenType("Bearer")
                .exp(validatedToken.getExpirationTime() != null ? validatedToken.getExpirationTime().getEpochSecond() : null)
                .iat(validatedToken.getIssuedAtTime() != null ? validatedToken.getIssuedAtTime().getEpochSecond() : null)
                .iss(validatedToken.getIssuer())
                .aud(validatedToken.getAudienceList().isEmpty() ? null : String.join(" ", validatedToken.getAudienceList()))
                .jti(validatedToken.getTokenIdentifier())
                .build();
    }

    private DecodedJwt decodeAndValidateRefreshToken(String refreshToken) {
        DecodedJwt decoded;
        try {
            decoded = jwtCodec.validateAndDecode(refreshToken);
            jwtCodec.verifyTokenTimeWindow(decoded);
        } catch (JwtException e) {
            throw OAuthException.invalidRefreshGrant("Invalid refresh token: " + e.getReason());
        }

        if (!OAuthConstants.REFRESH_TOKEN_HEADER_TYPE.equals(decoded.getTokenType())) {
            throw OAuthException.invalidRefreshGrant("Provided token is not a refresh token");
        }

        return decoded;
    }

    private void validateRefreshTokenState(RefreshToken storedToken) {
        if (storedToken.isRotated()) {
            refreshTokenService.revokeEntireFamily(storedToken.getFamilyId());
            throw OAuthException.invalidRefreshGrant(
                    "Refresh token already used, entire family has been revoked"
            );
        }

        if (storedToken.isExpired()) {
            throw OAuthException.invalidRefreshGrant("Refresh token has expired");
        }
    }

    private String generateAccessToken(String subject, String clientId, Set<String> scopes, Instant issuedAt) {
        String tokenId = UUID.randomUUID().toString();
        Instant expiration = issuedAt.plus(authProperties.getAccessTokenTimeToLive());

        Map<String, Object> claimSet = buildBaseClaims(subject, OAuthConstants.ACCESS_TOKEN_AUDIENCE, tokenId, issuedAt, expiration);

        if (clientId != null) {
            claimSet.put("client_id", clientId);
        }
        claimSet.put("scope", String.join(" ", scopes));

        return jwtCodec.createSignedToken(OAuthConstants.ACCESS_TOKEN_HEADER_TYPE, claimSet);
    }

    private String generateRefreshToken(Long userId, String clientId, String familyId, String subject, Instant issuedAt) {
        String tokenId = UUID.randomUUID().toString();
        Instant expiration = issuedAt.plus(authProperties.getRefreshTokenTimeToLive());

        refreshTokenService.storeNewRefreshToken(tokenId, userId, clientId, familyId, expiration);

        Map<String, Object> claimSet = buildBaseClaims(subject, OAuthConstants.REFRESH_TOKEN_AUDIENCE, tokenId, issuedAt, expiration);
        claimSet.put("family_id", familyId);

        if (clientId != null) {
            claimSet.put("client_id", clientId);
        }

        return jwtCodec.createSignedToken(OAuthConstants.REFRESH_TOKEN_HEADER_TYPE, claimSet);
    }

    private Map<String, Object> buildBaseClaims(String subject, String audience, String tokenId, Instant issuedAt, Instant expiration) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("iss", authProperties.getTokenIssuer());
        claims.put("sub", subject);
        claims.put("aud", audience);
        claims.put("iat", issuedAt.getEpochSecond());
        claims.put("exp", expiration.getEpochSecond());
        claims.put("jti", tokenId);
        return claims;
    }

    private String buildSubject(User user) {
        return "u-" + user.getId();
    }

    private TokenDeliveryResponse buildTokenResponse(String accessToken, String refreshToken) {
        return TokenDeliveryResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(authProperties.getAccessTokenTimeToLive().getSeconds())
                .refreshToken(refreshToken)
                .build();
    }

    public TokenDeliveryResponse issueToken(
            GrantFlow grantType,
            String authorizationHeader,
            UserCredentialsRequest credentialsBody) {

        log.debug("Processing token request with grant type: {}", grantType);

        return switch (grantType) {
            case PASSWORD -> {
                if (credentialsBody == null ||
                        StringUtils.isAnyBlank(credentialsBody.getUsername(), credentialsBody.getPassword())) {
                    log.warn("Password grant missing username or password");
                    throw OAuthException.malformedRequest("Username and password are required for password grant");
                }
                yield processPasswordGrant(
                        credentialsBody.getUsername(),
                        credentialsBody.getPassword()
                );
            }
            case CLIENT_CREDENTIALS -> {
                BasicAuthCredentials clientCredentials = BasicAuthCredentials.extractFromHeader(authorizationHeader);
                yield processClientCredentialsGrant(
                        clientCredentials.clientId(),
                        clientCredentials.clientSecret()
                );
            }
        };
    }
}