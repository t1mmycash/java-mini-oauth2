package ru.yandex.practicum.oauth0.auth.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    @Id
    private String id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "client_id")
    private String clientId;

    @Column(name = "family_id", nullable = false)
    private String familyId;

    @Column(nullable = false)
    private Instant exp;

    @Column(nullable = false)
    private boolean rotated;

    public boolean isExpired() {
        return Instant.now().isAfter(exp);
    }

    public boolean isUsable() {
        return !rotated && !isExpired();
    }

    public void invalidate() {
        this.rotated = true;
    }
}
