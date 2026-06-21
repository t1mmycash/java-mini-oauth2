package ru.yandex.practicum.oauth0.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.oauth0.auth.model.RefreshToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken r SET r.rotated = true WHERE r.familyId = :familyId")
    int rotateFamilyTokens(@Param("familyId") String familyId);

    @Query("SELECT r FROM RefreshToken r WHERE r.userId = :userId AND r.rotated = false")
    List<RefreshToken> findActiveTokensByUser(@Param("userId") Long userId);

    @Query("SELECT r FROM RefreshToken r WHERE r.familyId = :familyId AND r.rotated = false")
    List<RefreshToken> findUsableTokensInFamily(@Param("familyId") String familyId);

    @Query("SELECT COUNT(r) > 0 FROM RefreshToken r WHERE r.familyId = :familyId AND r.rotated = true")
    boolean hasRotatedTokensInFamily(@Param("familyId") String familyId);

    @Modifying
    @Transactional
    @Query("DELETE FROM RefreshToken r WHERE r.exp < :cutoffDate")
    int deleteExpiredTokens(@Param("cutoffDate") Instant cutoffDate);

    Optional<RefreshToken> findByIdAndRotatedFalse(String id);
}
