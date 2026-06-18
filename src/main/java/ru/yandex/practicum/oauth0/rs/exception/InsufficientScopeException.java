package ru.yandex.practicum.oauth0.rs.exception;

import lombok.Getter;

@Getter
public class InsufficientScopeException extends RuntimeException {

    private final String missingScope;

    public InsufficientScopeException(String missingScope) {
        super("Required scope not present: " + missingScope);
        this.missingScope = missingScope;
    }

    public InsufficientScopeException(String missingScope, Throwable cause) {
        super("Required scope not present: " + missingScope, cause);
        this.missingScope = missingScope;
    }
}
