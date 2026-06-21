package ru.yandex.practicum.oauth0.auth;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication(scanBasePackages = {
        "ru.yandex.practicum.oauth0.auth",
        "ru.yandex.practicum.oauth0.common"
})
public class AuthApp {

    public static void main(String[] args) {
        new SpringApplicationBuilder(AuthApp.class)
                .properties("server.port=9000")
                .run(args);
    }
}
