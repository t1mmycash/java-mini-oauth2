package ru.yandex.practicum.oauth0.rs.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.yandex.practicum.oauth0.common.OAuthConstants;
import ru.yandex.practicum.oauth0.common.config.AuthProperties;
import ru.yandex.practicum.oauth0.common.jwt.DecodedJwt;
import ru.yandex.practicum.oauth0.common.jwt.JwtCodec;
import ru.yandex.practicum.oauth0.common.jwt.JwtException;
import ru.yandex.practicum.oauth0.common.revocation.RevocationStore;
import ru.yandex.practicum.oauth0.rs.security.ResourcePrincipal;

import java.io.IOException;
import java.util.HashSet;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String PRINCIPAL_ATTRIBUTE_NAME = "authenticatedPrincipal";
    private static final String BEARER_TOKEN_PREFIX = "Bearer ";

    private final JwtCodec tokenCodec;
    private final AuthProperties securitySettings;
    private final RevocationStore revocationRegistry;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String requestPath = request.getRequestURI();
        return !requestPath.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader == null ||
                !authorizationHeader.regionMatches(true, 0, BEARER_TOKEN_PREFIX, 0, BEARER_TOKEN_PREFIX.length())) {
            sendUnauthorizedResponse(response, "Bearer token not provided");
            return;
        }

        String rawToken = authorizationHeader.substring(BEARER_TOKEN_PREFIX.length()).trim();

        DecodedJwt verifiedToken;
        try {
            verifiedToken = tokenCodec.validateAndDecode(rawToken);
            tokenCodec.verifyTokenTimeWindow(verifiedToken);
        } catch (JwtException exception) {
            sendUnauthorizedResponse(response, "Invalid token: " + exception.getReason().name().toLowerCase());
            return;
        }

        if (revocationRegistry.isTokenRevoked(verifiedToken.getTokenIdentifier())) {
            sendUnauthorizedResponse(response, "Token has been revoked");
            return;
        }

        String expectedIssuer = securitySettings.getTokenIssuer();
        boolean issuerValid = expectedIssuer.equals(verifiedToken.getIssuer());
        boolean audienceValid = verifiedToken.getAudienceList().contains(OAuthConstants.ACCESS_TOKEN_AUDIENCE);

        if (!issuerValid || !audienceValid) {
            sendUnauthorizedResponse(response, "Issuer or audience validation failed");
            return;
        }

        ResourcePrincipal principal = new ResourcePrincipal(
                verifiedToken.getSubject(),
                new HashSet<>(verifiedToken.getScopeList())
        );

        request.setAttribute(PRINCIPAL_ATTRIBUTE_NAME, principal);
        filterChain.doFilter(request, response);
    }

    private void sendUnauthorizedResponse(HttpServletResponse response, String failureReason) throws IOException {
        log.info("Authentication failed: {}", failureReason);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"error\":\"invalid_token\",\"error_description\":\"" + failureReason + "\"}"
        );
    }
}
