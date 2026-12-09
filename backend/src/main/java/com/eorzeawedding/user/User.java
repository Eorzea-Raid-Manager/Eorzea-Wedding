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

    /** 게임 서버(월드). 닉네임 옆에 '닉네임@서버'로 보여 준다. 입력은 선택이다. */
    private String world;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    /** 가입할 때 동의한 시각과 약관 판. 이 기능 이전에 가입한 계정은 비어 있다. */
    @Column(name = "terms_agreed_at")
    private Instant termsAgreedAt;

    @Column(name = "terms_version")
    private String termsVersion;

    protected User() {
    }

    public User(String email, String passwordHash, String nickname, String world, Instant termsAgreedAt,
                String termsVersion) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.world = world;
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

    public String getWorld() {
        return world;
    }

    /** 다른 사람에게 보여 주는 이름. 서버가 있으면 '닉네임@서버'. */
    public String displayName() {
        return world == null || world.isBlank() ? nickname : nickname + "@" + world;
    }

    public void changeProfile(String nickname, String world) {
        this.nickname = nickname;
        this.world = world;
    }

    public Instant getTermsAgreedAt() {
        return termsAgreedAt;
    }

    public String getTermsVersion() {
        return termsVersion;
    }
}
