package com.eorzeawedding.invitation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "invitations")
public class Invitation {

    public static final String PRIVATE = "private";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wedding_id", nullable = false)
    private Long weddingId;

    @Column(nullable = false)
    private String slug;

    @Column(name = "template_id", nullable = false)
    private String templateId;

    @Column(name = "theme_preset", nullable = false)
    private String themePreset;

    @Column(name = "font_choice", nullable = false)
    private String fontChoice;

    @Column(name = "decoration_on", nullable = false)
    private boolean decorationOn = true;

    /** 첫 화면 연출과 스크롤 연출. 허용 목록은 InvitationOptions. */
    @Column(name = "intro_style", nullable = false)
    private String introStyle = InvitationOptions.DEFAULT_INTRO;

    @Column(name = "motion_style", nullable = false)
    private String motionStyle = InvitationOptions.DEFAULT_MOTION;

    @Column(name = "music_track", nullable = false)
    private String musicTrack = InvitationOptions.DEFAULT_MUSIC;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "text")
    private String introduction;

    @JdbcTypeCode(SqlTypes.JSON)
    private InvitationContent content = InvitationContent.empty();

    @Column(nullable = false)
    private String visibility = PRIVATE;

    /** 운영자가 차단한 시각. 비어 있지 않으면 주인이 공개할 수 없다. */
    @Column(name = "blocked_at")
    private Instant blockedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "updated_at", insertable = false)
    private Instant updatedAt;

    protected Invitation() {
    }

    public Invitation(Long weddingId, String slug) {
        this.weddingId = weddingId;
        this.slug = slug;
    }

    public void edit(String templateId, String themePreset, String fontChoice, boolean decorationOn,
                     String title, String introduction, InvitationContent content) {
        this.templateId = templateId;
        this.themePreset = themePreset;
        this.fontChoice = fontChoice;
        this.decorationOn = decorationOn;
        this.title = title;
        this.introduction = introduction;
        this.content = content;
    }

    /** 보관 기간이 지나 사진을 지운 뒤, 청첩장에 남은 사진 주소를 비운다. */
    public void clearPhotos() {
        this.content = content == null ? InvitationContent.empty() : content.withoutPhotos();
    }

    public void changeEffects(String introStyle, String motionStyle) {
        this.introStyle = introStyle;
        this.motionStyle = motionStyle;
    }

    public void changeMusic(String musicTrack) {
        this.musicTrack = musicTrack;
    }

    public String getMusicTrack() {
        return musicTrack;
    }

    public String getIntroStyle() {
        return introStyle;
    }

    public String getMotionStyle() {
        return motionStyle;
    }

    public void changeSlug(String slug) {
        this.slug = slug;
    }

    public void publish(String visibility, Instant now) {
        this.visibility = visibility;
        if (publishedAt == null) {
            publishedAt = now;
        }
    }

    public void unpublish() {
        this.visibility = PRIVATE;
        this.publishedAt = null;
    }

    public boolean isBlocked() {
        return blockedAt != null;
    }

    /** 차단하면 바로 비공개로 돌린다. */
    public void block(Instant now) {
        this.blockedAt = now;
        unpublish();
    }

    public void unblock() {
        this.blockedAt = null;
    }

    public boolean isPrivate() {
        return PRIVATE.equals(visibility);
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getWeddingId() {
        return weddingId;
    }

    public String getSlug() {
        return slug;
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getThemePreset() {
        return themePreset;
    }

    public String getFontChoice() {
        return fontChoice;
    }

    public boolean isDecorationOn() {
        return decorationOn;
    }

    public String getTitle() {
        return title;
    }

    public String getIntroduction() {
        return introduction;
    }

    public InvitationContent getContent() {
        return content;
    }

    public String getVisibility() {
        return visibility;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
