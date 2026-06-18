package ru.yandex.practicum.oauth0.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.oauth0.auth.dto.GrantFlow;
import ru.yandex.practicum.oauth0.auth.dto.TokenInspectionRequest;
import ru.yandex.practicum.oauth0.auth.dto.TokenInspectionResponse;
import ru.yandex.practicum.oauth0.auth.dto.UserCredentialsRequest;
import ru.yandex.practicum.oauth0.auth.dto.RefreshTokenRequest;
import ru.yandex.practicum.oauth0.auth.dto.TokenRevocationRequest;
import ru.yandex.practicum.oauth0.auth.dto.TokenDeliveryResponse;
import ru.yandex.practicum.oauth0.auth.exception.OAuthException;
import ru.yandex.practicum.oauth0.auth.service.TokenService;
import ru.yandex.practicum.oauth0.auth.http.BasicAuthCredentials;

@Slf4j
@RestController
@RequestMapping("/token")
@RequiredArgsConstructor
public class TokenController {

    private final TokenService tokenService;

    @PostMapping
    public TokenDeliveryResponse issueToken(
            @RequestParam("grantType") GrantFlow grantType,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @RequestBody(required = false) UserCredentialsRequest credentialsBody) {

        log.debug("Token request received with grant type: {}", grantType);

        return switch (grantType) {
            case PASSWORD -> {
                if (credentialsBody == null ||
                        StringUtils.isAnyBlank(credentialsBody.getUsername(), credentialsBody.getPassword())) {
                    log.warn("Password grant missing username or password");
                    throw OAuthException.malformedRequest("Username and password are required for password grant");
                }
                yield tokenService.processPasswordGrant(
                        credentialsBody.getUsername(),
                        credentialsBody.getPassword()
                );
            }
            case CLIENT_CREDENTIALS -> {
                BasicAuthCredentials clientCredentials = BasicAuthCredentials.extractFromHeader(authorizationHeader);
                yield tokenService.processClientCredentialsGrant(
                        clientCredentials.clientId(),
                        clientCredentials.clientSecret()
                );
            }
        };
    }

    @PostMapping("/refresh")
    public TokenDeliveryResponse refreshAccessToken(@Valid @RequestBody RefreshTokenRequest refreshRequest) {
        log.debug("Refresh token request received");
        return tokenService.processRefreshGrant(refreshRequest.getRefreshToken());
    }

    @PostMapping("/revoke")
    public ResponseEntity<Void> revokeToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @Valid @RequestBody TokenRevocationRequest revocationRequest) {

        log.debug("Token revocation request received");

        BasicAuthCredentials clientCredentials = BasicAuthCredentials.extractFromHeader(authorizationHeader);
        tokenService.processRevocation(
                clientCredentials.clientId(),
                clientCredentials.clientSecret(),
                revocationRequest.getToken()
        );

        return ResponseEntity.ok().build();
    }

    @PostMapping("/introspect")
    public TokenInspectionResponse inspectToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @Valid @RequestBody TokenInspectionRequest inspectionRequest) {

        log.debug("Token introspection request received");

        BasicAuthCredentials clientCredentials = BasicAuthCredentials.extractFromHeader(authorizationHeader);
        return tokenService.processIntrospection(
                clientCredentials.clientId(),
                clientCredentials.clientSecret(),
                inspectionRequest.getToken()
        );
    }
}
