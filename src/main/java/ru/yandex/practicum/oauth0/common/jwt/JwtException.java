package ru.yandex.practicum.oauth0.common.jwt;

import lombok.Getter;

@Getter
public class JwtException extends RuntimeException {

    public enum FailureReason {
        MALFORMED,
        ALG_MISMATCH,
        INVALID_SIGNATURE,
        EXPIRED
    }

    private final FailureReason reason;

    public JwtException(FailureReason reason, String errorMessage) {
        super(errorMessage);
        this.reason = reason;
    }

    public JwtException(FailureReason reason, String errorMessage, Throwable cause) {
        super(errorMessage, cause);
        this.reason = reason;
    }
}
