package com.eorzeawedding.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String nickname;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    /** 가입할 때 동의한 시각과 약관 판. 이 기능 이전에 가입한 계정은 비어 있다. */
    @Column(name = "terms_agreed_at")
    private Instant termsAgreedAt;

    @Column(name = "terms_version")
    private String termsVersion;

    protected User() {
    }

    public User(String email, String passwordHash, String nickname, Instant termsAgreedAt, String termsVersion) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.termsAgreedAt = termsAgreedAt;
        this.termsVersion = termsVersion;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public Instant getTermsAgreedAt() {
        return termsAgreedAt;
    }

    public String getTermsVersion() {
        return termsVersion;
    }
}
