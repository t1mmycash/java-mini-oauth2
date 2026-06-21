package ru.yandex.practicum.oauth0;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.yandex.practicum.oauth0.auth.AuthApp;

@SpringBootTest(
        classes = AuthApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.profiles.active=test",
                "oauth.auth-secret=dGVzdC1zZWNyZXQta2V5LWZvci10ZXN0aW5nLW9ubHktMzJi"
        }
)
@ActiveProfiles("test")
public abstract class AbstractAuthIntegrationTest extends AbstractIntegrationTest {
}
