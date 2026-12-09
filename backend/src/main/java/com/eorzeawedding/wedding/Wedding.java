package com.eorzeawedding.wedding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "weddings")
public class Wedding {

    public static final String PLANNING = "planning";
    public static final String COMPLETED = "completed";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private String title;

    @Column(name = "groom_character")
    private String groomCharacter;

    @Column(name = "bride_character")
    private String brideCharacter;

    private String world;

    @Column(name = "ceremony_date")
    private Instant ceremonyDate;

    @Column(name = "ceremony_location")
    private String ceremonyLocation;

    @Column(nullable = false)
    private String status = PLANNING;

    /** 사진 보관 기간(180일)의 기준 시점. status 가 completed 일 때만 값이 있다. */
    @Column(name = "completed_at")
    private Instant completedAt;

    /** 보관 기간이 지나 사진을 지운 시각. 비어 있으면 아직 지우지 않았다. */
    @Column(name = "photos_purged_at")
    private Instant photosPurgedAt;

    @Column(nullable = false)
    private String visibility = "private";

    protected Wedding() {
    }

    public Wedding(Long ownerId, String title) {
        this.ownerId = ownerId;
        this.title = title;
    }

    public void edit(String title, String groomCharacter, String brideCharacter, String world,
                     Instant ceremonyDate, String ceremonyLocation) {
        this.title = title;
        this.groomCharacter = groomCharacter;
        this.brideCharacter = brideCharacter;
        this.world = world;
        this.ceremonyDate = ceremonyDate;
        this.ceremonyLocation = ceremonyLocation;
    }

    public void complete(Instant now) {
        this.status = COMPLETED;
        this.completedAt = now;
        // 다시 완료 처리하면 보관 기간을 처음부터 센다.
        this.photosPurgedAt = null;
    }

    public void markPhotosPurged(Instant now) {
        this.photosPurgedAt = now;
    }

    public Instant getPhotosPurgedAt() {
        return photosPurgedAt;
    }

    public void reopen() {
        this.status = PLANNING;
        this.completedAt = null;
    }

    public boolean isCompleted() {
        return COMPLETED.equals(status);
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getGroomCharacter() {
        return groomCharacter;
    }

    public String getBrideCharacter() {
        return brideCharacter;
    }

    public String getWorld() {
        return world;
    }

    public Instant getCeremonyDate() {
        return ceremonyDate;
    }

    public String getCeremonyLocation() {
        return ceremonyLocation;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getVisibility() {
        return visibility;
    }
}
