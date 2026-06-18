package ru.yandex.practicum.oauth0.common;

public final class OAuthConstants {

    public static final String ACCESS_TOKEN_HEADER_TYPE = "at+jwt";
    public static final String REFRESH_TOKEN_HEADER_TYPE = "rt+jwt";
    public static final String ACCESS_TOKEN_AUDIENCE = "payments-api";
    public static final String REFRESH_TOKEN_AUDIENCE = "auth-server";

    private OAuthConstants() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
