package ru.yandex.practicum.oauth0.common.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Base64;

@Slf4j
@Getter
@Component
public class AuthProperties {

    private static final ObjectMapper JSON_PARSER = new ObjectMapper();

    private final String configurationFilePath;
    private final String hmacSecretFromProperty;

    private Duration accessTokenTimeToLive;
    private Duration refreshTokenTimeToLive;
    private Duration clockSkew;
    private String tokenIssuer;
    private byte[] hmacSigningKey;

    public AuthProperties(
            @Value("${oauth.config.path:config/auth.json}") String configurationFilePath,
            @Value("${oauth.auth-secret:}") String hmacSecretFromProperty) {
        this.configurationFilePath = configurationFilePath;
        this.hmacSecretFromProperty = hmacSecretFromProperty;
    }

    @PostConstruct
    void initializeConfiguration() {
        JsonNode configNode = readConfigurationFile();

        this.accessTokenTimeToLive = Duration.ofSeconds(
                configNode.path("accessttl").asLong(900)
        );

        this.refreshTokenTimeToLive = Duration.ofDays(
                configNode.path("refreshttl").asLong(30)
        );

        this.clockSkew = Duration.ofSeconds(
                configNode.path("skew").asLong(30)
        );

        this.tokenIssuer = configNode.path("issuer").asText("mini-oauth2");

        String hmacSecret = resolveHmacSecret(configNode.path("auth_secret").asText(""));

        if (StringUtils.isBlank(hmacSecret)) {
            throw new IllegalStateException(
                    "HMAC signing secret is not configured. Please set the AUTH_SECRET environment variable, " +
                            "or the oauth.auth-secret Spring property, or add auth_secret to " + configurationFilePath
            );
        }

        try {
            this.hmacSigningKey = Base64.getDecoder().decode(hmacSecret.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "AUTH_SECRET must be a valid Base64-encoded key",
                    exception
            );
        }

        log.info(
                "Configuration loaded successfully from '{}': issuer={}, accessTtl={}s, refreshTtl={}d, skew={}s",
                configurationFilePath,
                tokenIssuer,
                accessTokenTimeToLive.getSeconds(),
                refreshTokenTimeToLive.toDays(),
                clockSkew.getSeconds()
        );
    }

    private String resolveHmacSecret(String secretFromJson) {
        String secretFromEnvironment = System.getenv("AUTH_SECRET");

        if (StringUtils.isNotBlank(secretFromEnvironment)) {
            log.debug("Using HMAC secret from environment variable AUTH_SECRET");
            return secretFromEnvironment;
        }

        if (StringUtils.isNotBlank(hmacSecretFromProperty)) {
            log.debug("Using HMAC secret from Spring property oauth.auth-secret");
            return hmacSecretFromProperty;
        }

        log.debug("Using HMAC secret from JSON configuration file");
        return secretFromJson;
    }

    private JsonNode readConfigurationFile() {
        try (InputStream inputStream = openConfigurationStream()) {
            return JSON_PARSER.readTree(inputStream);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to read configuration from " + configurationFilePath,
                    exception
            );
        }
    }

    private InputStream openConfigurationStream() throws IOException {
        File configFile = new File(configurationFilePath);

        if (configFile.exists()) {
            log.debug("Loading configuration from file system: {}", configurationFilePath);
            return Files.newInputStream(configFile.toPath());
        }

        InputStream classpathResource = getClass().getClassLoader()
                .getResourceAsStream(configurationFilePath);

        if (classpathResource != null) {
            log.debug("Loading configuration from classpath: {}", configurationFilePath);
            return classpathResource;
        }

        throw new IOException(
                "Configuration file not found at '" + configurationFilePath +
                        "' (checked filesystem and classpath)"
        );
    }
}
