package ru.yandex.practicum.oauth0.auth.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserCredentialsRequest {

    private String username;
    private String password;
}
