package com.eorzeawedding.sheet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 모집글 신고. 같은 사람은 같은 글을 한 번만 신고할 수 있다. */
@Entity
@Table(name = "sheet_reports")
public class SheetReport {

    public static final String OPEN = "open";
    public static final String RESOLVED = "resolved";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sheet_id", nullable = false)
    private Long sheetId;

    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;

    @Column(nullable = false)
    private String reason;

    private String detail;

    @Column(nullable = false)
    private String status = OPEN;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected SheetReport() {
    }

    public SheetReport(Long sheetId, Long reporterId, String reason, String detail) {
        this.sheetId = sheetId;
        this.reporterId = reporterId;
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

    public Long getSheetId() {
        return sheetId;
    }

    public Long getReporterId() {
        return reporterId;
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
