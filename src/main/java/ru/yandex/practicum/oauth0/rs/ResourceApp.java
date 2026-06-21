package ru.yandex.practicum.oauth0.rs;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication(
        scanBasePackages = {
                "ru.yandex.practicum.oauth0.rs",
                "ru.yandex.practicum.oauth0.common"
        },
        exclude = {
                DataSourceAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                JpaRepositoriesAutoConfiguration.class
        })
public class ResourceApp {

    public static void main(String[] args) {
        new SpringApplicationBuilder(ResourceApp.class)
                .properties("server.port=8081")
                .run(args);
    }
}
