package com.eorzeawedding.sheet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 저장해 둔 언약시트 검색 조건. */
@Entity
@Table(name = "sheet_saved_searches")
public class SavedSearch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String query;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SavedSearch() {
    }

    public SavedSearch(Long userId, String name, String query) {
        this.userId = userId;
        this.name = name;
        this.query = query;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getQuery() {
        return query;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
