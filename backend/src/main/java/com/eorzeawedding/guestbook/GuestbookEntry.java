package com.eorzeawedding.guestbook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "guestbook_entries")
public class GuestbookEntry {

    public static final String VISIBLE = "visible";
    public static final String HIDDEN = "hidden";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wedding_id", nullable = false)
    private Long weddingId;

    @Column(name = "author_name", nullable = false)
    private String authorName;

    private String world;

    @Column(nullable = false)
    private String content;

    @Column(nullable = false)
    private String visibility = VISIBLE;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected GuestbookEntry() {
    }

    public GuestbookEntry(Long weddingId, String authorName, String world, String content) {
        this.weddingId = weddingId;
        this.authorName = authorName;
        this.world = world;
        this.content = content;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    public Long getId() {
        return id;
    }

    public Long getWeddingId() {
        return weddingId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getWorld() {
        return world;
    }

    public String getContent() {
        return content;
    }

    public String getVisibility() {
        return visibility;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
