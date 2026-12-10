package com.eorzeawedding.inquiry;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 사이트 문의 한 건. 비로그인 문의는 userId 가 없다. */
@Entity
@Table(name = "inquiries")
public class Inquiry {

    public static final String OPEN = "open";
    public static final String ANSWERED = "answered";
    public static final String DONE = "done";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false)
    private String status = OPEN;

    @Column(name = "admin_note")
    private String adminNote;

    @Column(name = "access_token", nullable = false)
    private String accessToken;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected Inquiry() {
    }

    public Inquiry(Long userId, String email, String category, String subject, String accessToken) {
        this.userId = userId;
        this.email = email;
        this.category = category;
        this.subject = subject;
        this.accessToken = accessToken;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getCategory() {
        return category;
    }

    public String getSubject() {
        return subject;
    }

    public String getStatus() {
        return status;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public boolean isDone() {
        return DONE.equals(status);
    }

    /** 상태를 바꾼다. 처리 완료가 되면 시각을 남기고, 다시 열리면 지운다. */
    public void changeStatus(String next, Instant now) {
        this.status = next;
        this.updatedAt = now;
        this.resolvedAt = DONE.equals(next) ? now : null;
    }

    public void setAdminNote(String note) {
        this.adminNote = note;
    }

    public void touch(Instant now) {
        this.updatedAt = now;
    }
}
