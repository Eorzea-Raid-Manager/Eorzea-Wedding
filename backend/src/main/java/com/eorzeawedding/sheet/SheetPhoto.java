package com.eorzeawedding.sheet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "sheet_photos")
public class SheetPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sheet_id", nullable = false)
    private Long sheetId;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    @Column(name = "focus_x", nullable = false)
    private int focusX = 50;

    @Column(name = "focus_y", nullable = false)
    private int focusY = 50;

    @Column(name = "zoom", nullable = false)
    private int zoom = 100;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected SheetPhoto() {
    }

    public SheetPhoto(Long sheetId, String objectKey, String contentType, int sizeBytes) {
        this.sheetId = sheetId;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
    }

    public Long getId() {
        return id;
    }

    public Long getSheetId() {
        return sheetId;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getContentType() {
        return contentType;
    }

    public int getFocusX() {
        return focusX;
    }

    public int getFocusY() {
        return focusY;
    }

    public int getZoom() {
        return zoom;
    }

    public void setFocus(int x, int y, int zoom) {
        this.focusX = x;
        this.focusY = y;
        this.zoom = zoom;
    }
}
