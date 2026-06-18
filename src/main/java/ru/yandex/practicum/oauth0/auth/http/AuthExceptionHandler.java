package ru.yandex.practicum.oauth0.auth.http;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ru.yandex.practicum.oauth0.auth.dto.OAuthError;
import ru.yandex.practicum.oauth0.auth.exception.OAuthException;

@Slf4j
@RestControllerAdvice
public class AuthExceptionHandler {

    @ExceptionHandler(OAuthException.class)
    public ResponseEntity<OAuthError> handleOAuthError(OAuthException exception) {
        log.warn("OAuth error: status={}, code={}, message={}",
                exception.getHttpStatus().value(),
                exception.getErrorCode(),
                exception.getMessage());

        return ResponseEntity
                .status(exception.getHttpStatus())
                .body(new OAuthError(exception.getErrorCode(), exception.getMessage()));
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<OAuthError> handleBadRequestErrors(Exception exception) {
        log.warn("Bad request: {}", exception.getMessage());

        return ResponseEntity
                .badRequest()
                .body(new OAuthError("invalid_request", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<OAuthError> handleUnsupportedGrantType(MethodArgumentTypeMismatchException exception) {
        log.warn("Unsupported parameter value: {}", exception.getMessage());

        return ResponseEntity
                .badRequest()
                .body(new OAuthError(
                        "unsupported_grant_type",
                        "Unsupported value for '" + exception.getName() + "'"
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<OAuthError> handleUnexpectedError(Exception exception) {
        log.error("Unexpected server error", exception);

        return ResponseEntity
                .status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new OAuthError(
                        "server_error",
                        "An unexpected error occurred"
                ));
    }
}
