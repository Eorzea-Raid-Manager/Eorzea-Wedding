package com.eorzeawedding.sheet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 언약시트(모집글) 하나. 항목 값은 JSON 글자로 담고, 항목 정의는 {@link SheetSchema} 에 있다. */
@Entity
@Table(name = "sheets")
public class Sheet {

    public static final String OPEN = "open";
    public static final String CONTACTING = "contacting";
    public static final String CLOSED = "closed";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private String status = OPEN;

    @Column(nullable = false)
    private boolean published;

    @Column(nullable = false)
    private boolean hidden;

    @Column(name = "character_name")
    private String characterName;

    @Column(name = "kakao_url")
    private String kakaoUrl;

    @Column(name = "adult_confirmed", nullable = false)
    private boolean adultConfirmed;

    @Column(nullable = false, length = 20000)
    private String content = "{}";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    /** 처음(또는 다시) 올린 시각. 저장한 검색 조건의 새 글 알림이 쓴다. */
    @Column(name = "published_at")
    private Instant publishedAt;

    /** 마지막으로 끌어올린 시각. */
    @Column(name = "bumped_at")
    private Instant bumpedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Sheet() {
    }

    public Sheet(Long ownerId) {
        this.ownerId = ownerId;
    }

    public void edit(String content, String characterName, String kakaoUrl, boolean adultConfirmed) {
        this.content = content;
        this.characterName = characterName;
        this.kakaoUrl = kakaoUrl;
        this.adultConfirmed = adultConfirmed;
        this.updatedAt = Instant.now();
    }

    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public void setPublished(boolean published) {
        if (published && !this.published) {
            this.publishedAt = Instant.now();
        }
        this.published = published;
        this.updatedAt = Instant.now();
    }

    public void bump(Instant now) {
        this.bumpedAt = now;
    }

    /** 목록에서 순서를 정하는 시각. 만든 때, 올린 때, 끌어올린 때 중 가장 늦은 것. */
    public Instant listedAt() {
        Instant latest = createdAt;
        if (publishedAt != null && publishedAt.isAfter(latest)) {
            latest = publishedAt;
        }
        if (bumpedAt != null && bumpedAt.isAfter(latest)) {
            latest = bumpedAt;
        }
        return latest;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getBumpedAt() {
        return bumpedAt;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getStatus() {
        return status;
    }

    public boolean isPublished() {
        return published;
    }

    public boolean isHidden() {
        return hidden;
    }

    public String getCharacterName() {
        return characterName;
    }

    public String getKakaoUrl() {
        return kakaoUrl;
    }

    public boolean isAdultConfirmed() {
        return adultConfirmed;
    }

    public String getContent() {
        return content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
