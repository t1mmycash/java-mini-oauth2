package ru.yandex.practicum.oauth0.auth.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class OAuthException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final String errorCode;

    public OAuthException(HttpStatus httpStatus, String errorCode, String description) {
        super(description);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    public static OAuthException malformedRequest(String details) {
        return new OAuthException(
                HttpStatus.BAD_REQUEST,
                "invalid_request",
                details
        );
    }

    public static OAuthException tokenRevokedOrExpired() {
        return new OAuthException(
                HttpStatus.UNAUTHORIZED,
                "invalid_token",
                "Token has been revoked or expired"
        );
    }

    public static OAuthException serverError(String details) {
        return new OAuthException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "server_error",
                details
        );
    }

    public static OAuthException clientAuthenticationFailed() {
        return new OAuthException(
                HttpStatus.UNAUTHORIZED,
                "invalid_client",
                "Client authentication failed"
        );
    }

    public static OAuthException userAuthenticationFailed() {
        return new OAuthException(
                HttpStatus.UNAUTHORIZED,
                "invalid_grant",
                "Invalid username or password"
        );
    }

    public static OAuthException invalidRefreshGrant(String reason) {
        return new OAuthException(
                HttpStatus.BAD_REQUEST,
                "invalid_grant",
                reason
        );
    }

    public static OAuthException unsupportedGrantType() {
        return new OAuthException(
                HttpStatus.BAD_REQUEST,
                "unsupported_grant_type",
                "The specified grant type is not supported"
        );
    }

    public static OAuthException insufficientScope(String requiredScope) {
        return new OAuthException(
                HttpStatus.FORBIDDEN,
                "insufficient_scope",
                "Required scope missing: " + requiredScope
        );
    }
}
