package com.eorzeawedding.sheet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 모집글에 낸 지원서. 지원자의 캐릭터명은 수락된 뒤에만 모집자에게 보인다. */
@Entity
@Table(name = "sheet_applications")
public class SheetApplication {

    public static final String PENDING = "pending";
    public static final String ACCEPTED = "accepted";
    public static final String DECLINED = "declined";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sheet_id", nullable = false)
    private Long sheetId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    @Column(name = "character_name", nullable = false)
    private String characterName;

    private String message;

    @Column(nullable = false)
    private String status = PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    /** 수락하거나 거절한 시각. 알림 메일이 최근 처리분을 고르는 데 쓴다. */
    @Column(name = "decided_at")
    private Instant decidedAt;

    protected SheetApplication() {
    }

    public SheetApplication(Long sheetId, Long applicantId, String characterName, String message) {
        this.sheetId = sheetId;
        this.applicantId = applicantId;
        this.characterName = characterName;
        this.message = message;
    }

    public void setStatus(String status) {
        this.status = status;
        if (!PENDING.equals(status)) {
            this.decidedAt = Instant.now();
        }
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getSheetId() {
        return sheetId;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public String getCharacterName() {
        return characterName;
    }

    public String getMessage() {
        return message;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
