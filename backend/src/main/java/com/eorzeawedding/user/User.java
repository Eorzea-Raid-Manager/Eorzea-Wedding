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

    /** 소셜 로그인으로만 가입한 계정은 비밀번호가 없다. */
    @Column(name = "password_hash")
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

    /** 이메일 인증을 마친 시각. 비어 있으면 아직 인증 전이다. */
    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    /** 운영자가 이용을 정지한 시각과 사유. 비어 있으면 정상 계정이다. */
    @Column(name = "suspended_at")
    private Instant suspendedAt;

    @Column(name = "suspend_reason")
    private String suspendReason;

    /** 새 회신이 오면 하루 한 번 요약 메일을 받을지. 기본은 켜짐. */
    @Column(name = "reply_notify", nullable = false)
    private boolean replyNotify = true;

    /** 언약시트에 새 지원이 오거나 내 지원이 수락되면 하루 한 번 요약 메일을 받을지. 기본은 켜짐. */
    @Column(name = "sheet_notify", nullable = false)
    private boolean sheetNotify = true;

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

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public boolean isReplyNotify() {
        return replyNotify;
    }

    public void setReplyNotify(boolean replyNotify) {
        this.replyNotify = replyNotify;
    }

    public boolean isSheetNotify() {
        return sheetNotify;
    }

    public void setSheetNotify(boolean sheetNotify) {
        this.sheetNotify = sheetNotify;
    }

    public void markEmailVerified(Instant now) {
        if (emailVerifiedAt == null) {
            emailVerifiedAt = now;
        }
    }

    public boolean isSuspended() {
        return suspendedAt != null;
    }

    public void suspend(String reason, Instant now) {
        this.suspendedAt = now;
        this.suspendReason = reason;
    }

    public void unsuspend() {
        this.suspendedAt = null;
        this.suspendReason = null;
    }

    public Instant getSuspendedAt() {
        return suspendedAt;
    }

    public String getSuspendReason() {
        return suspendReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean hasPassword() {
        return passwordHash != null;
    }

    public void clearPassword() {
        this.passwordHash = null;
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Instant getTermsAgreedAt() {
        return termsAgreedAt;
    }

    public String getTermsVersion() {
        return termsVersion;
    }
}
