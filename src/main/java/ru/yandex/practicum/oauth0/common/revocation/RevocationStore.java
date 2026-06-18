package ru.yandex.practicum.oauth0.common.revocation;

import java.time.Instant;

public interface RevocationStore {

    void addToRevocationList(String tokenIdentifier, Instant expirationMoment);

    boolean isTokenRevoked(String tokenIdentifier);
}
