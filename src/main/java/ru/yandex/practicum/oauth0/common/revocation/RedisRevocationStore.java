package ru.yandex.practicum.oauth0.common.revocation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisRevocationStore implements RevocationStore {

    private static final String REVOCATION_KEY_PREFIX = "revoked:jti:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void addToRevocationList(String tokenIdentifier, Instant expirationMoment) {
        long secondsUntilExpiration = Duration.between(Instant.now(), expirationMoment).getSeconds();
        long timeToLive = Math.max(1, secondsUntilExpiration);

        String redisKey = REVOCATION_KEY_PREFIX + tokenIdentifier;
        redisTemplate.opsForValue().set(redisKey, "revoked", Duration.ofSeconds(timeToLive));

        log.info("Token '{}' revoked in Redis for {} seconds", tokenIdentifier, timeToLive);
    }

    @Override
    public boolean isTokenRevoked(String tokenIdentifier) {
        String redisKey = REVOCATION_KEY_PREFIX + tokenIdentifier;
        Boolean exists = redisTemplate.hasKey(redisKey);
        return Boolean.TRUE.equals(exists);
    }
}
