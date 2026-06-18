package ru.yandex.practicum.oauth0.common.revocation;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@Profile("test")
public class InMemoryRevocationStore implements RevocationStore {

    private final Map<String, Instant> revokedTokensRegistry = new ConcurrentHashMap<>();

    @Override
    public void addToRevocationList(String tokenIdentifier, Instant expirationMoment) {
        revokedTokensRegistry.put(tokenIdentifier, expirationMoment);
        log.info("Token with identifier '{}' has been revoked (in-memory storage)", tokenIdentifier);
    }

    @Override
    public boolean isTokenRevoked(String tokenIdentifier) {
        Instant storedExpiration = revokedTokensRegistry.get(tokenIdentifier);

        if (storedExpiration == null) {
            return false;
        }

        if (Instant.now().isAfter(storedExpiration)) {
            revokedTokensRegistry.remove(tokenIdentifier);
            log.debug("Removed expired revocation entry for token: {}", tokenIdentifier);
            return false;
        }

        return true;
    }
}
