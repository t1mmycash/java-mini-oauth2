package ru.yandex.practicum.oauth0.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TokenInspectionRequest {

    @NotBlank
    private String token;
}
