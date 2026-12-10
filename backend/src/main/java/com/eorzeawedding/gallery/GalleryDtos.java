package com.eorzeawedding.gallery;

import java.time.Instant;
import java.util.List;

public final class GalleryDtos {

    private GalleryDtos() {
    }

    public record GalleryItem(Long id, String caption, String nickname, Instant createdAt, boolean mine) {
    }

    public record GalleryPage(List<GalleryItem> items, int page, int size, long total) {
    }

    public record ReportRequest(String reason, String detail) {
    }

    public record ActionRequest(String action) {
    }

    public record HiddenRequest(boolean hidden) {
    }

    public record AdminHiddenPhoto(Long postId, String caption, String nickname) {
    }

    public record AdminGalleryReport(Long id, Long postId, String reason, String detail, Instant createdAt,
                                     String caption, String nickname, boolean postHidden) {
    }
}
