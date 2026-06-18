package ru.yandex.practicum.oauth0.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TokenDeliveryResponse {

    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;
    private final String refreshToken;
}
