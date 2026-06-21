package ru.yandex.practicum.oauth0.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.oauth0.auth.model.RefreshToken;
import ru.yandex.practicum.oauth0.auth.repository.RefreshTokenRepository;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional
    public RefreshToken storeNewRefreshToken(
            String tokenId,
            Long userId,
            String clientId,
            String familyId,
            Instant expirationTime) {

        log.debug("Creating new refresh token: jti={}, family={}, user={}",
                tokenId, familyId, userId);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setId(tokenId);
        refreshToken.setUserId(userId);
        refreshToken.setClientId(clientId);
        refreshToken.setFamilyId(familyId);
        refreshToken.setExp(expirationTime);
        refreshToken.setRotated(false);

        RefreshToken saved = refreshTokenRepository.save(refreshToken);
        log.debug("Refresh token stored successfully: {}", saved.getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<RefreshToken> lookupToken(String tokenId) {
        log.trace("Looking up refresh token: {}", tokenId);
        return refreshTokenRepository.findById(tokenId);
    }

    @Transactional
    public void rotateToken(RefreshToken token) {
        log.debug("Rotating refresh token: jti={}, family={}", token.getId(), token.getFamilyId());
        token.setRotated(true);
        refreshTokenRepository.save(token);
        log.debug("Refresh token marked as rotated: {}", token.getId());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeEntireFamily(String familyId) {
        log.warn("Revoking entire token family due to replay detection: familyId={}", familyId);

        int affectedCount = refreshTokenRepository.rotateFamilyTokens(familyId);

        log.warn("Token family revocation completed: {} tokens were invalidated in family {}",
                affectedCount, familyId);
    }

    @Transactional(readOnly = true)
    public boolean isTokenValidAndUsable(String tokenId) {
        return refreshTokenRepository.findById(tokenId)
                .map(token -> !token.isRotated() && !token.isExpired())
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public Optional<RefreshToken> findUsableToken(String tokenId) {
        return refreshTokenRepository.findByIdAndRotatedFalse(tokenId)
                .filter(token -> !token.isExpired());
    }

    @Transactional
    public void cleanupExpiredTokens(Instant cutoffTime) {
        int deleted = refreshTokenRepository.deleteExpiredTokens(cutoffTime);
        if (deleted > 0) {
            log.info("Cleaned up {} expired refresh tokens", deleted);
        }
    }
}
