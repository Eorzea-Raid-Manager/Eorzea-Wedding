package com.eorzeawedding.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "wedding_invites")
public class WeddingInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wedding_id", nullable = false)
    private Long weddingId;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private String permission;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "used_by")
    private Long usedBy;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected WeddingInvite() {
    }

    public WeddingInvite(Long weddingId, String tokenHash, String role, String permission, Long createdBy,
                         Instant expiresAt) {
        this.weddingId = weddingId;
        this.tokenHash = tokenHash;
        this.role = role;
        this.permission = permission;
        this.createdBy = createdBy;
        this.expiresAt = expiresAt;
    }

    public Long getId() {
        return id;
    }

    public Long getWeddingId() {
        return weddingId;
    }

    public String getRole() {
        return role;
    }

    public String getPermission() {
        return permission;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
