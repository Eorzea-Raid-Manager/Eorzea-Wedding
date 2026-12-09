package com.eorzeawedding.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 하객이 올린 신고. 방명록 글 또는 청첩장 전체를 대상으로 한다. */
@Entity
@Table(name = "reports")
public class Report {

    public static final String GUESTBOOK = "guestbook";
    public static final String INVITATION = "invitation";
    public static final String OPEN = "open";
    public static final String RESOLVED = "resolved";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wedding_id", nullable = false)
    private Long weddingId;

    @Column(nullable = false)
    private String kind;

    @Column(name = "target_id")
    private Long targetId;

    @Column(nullable = false)
    private String reason;

    private String detail;

    @Column(nullable = false)
    private String status = OPEN;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected Report() {
    }

    public Report(Long weddingId, String kind, Long targetId, String reason, String detail) {
        this.weddingId = weddingId;
        this.kind = kind;
        this.targetId = targetId;
        this.reason = reason;
        this.detail = detail;
    }

    public void resolve(Instant now) {
        this.status = RESOLVED;
        this.resolvedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getWeddingId() {
        return weddingId;
    }

    public String getKind() {
        return kind;
    }

    public Long getTargetId() {
        return targetId;
    }

    public String getReason() {
        return reason;
    }

    public String getDetail() {
        return detail;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
