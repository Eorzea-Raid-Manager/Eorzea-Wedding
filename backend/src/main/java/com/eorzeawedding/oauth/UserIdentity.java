package com.eorzeawedding.oauth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 계정에 연결된 외부 로그인(Google 등). */
@Entity
@Table(name = "user_identities")
public class UserIdentity {

    public static final String GOOGLE = "google";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String provider;

    @Column(nullable = false)
    private String subject;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected UserIdentity() {
    }

    public UserIdentity(Long userId, String provider, String subject) {
        this.userId = userId;
        this.provider = provider;
        this.subject = subject;
    }

    public Long getUserId() {
        return userId;
    }
}
