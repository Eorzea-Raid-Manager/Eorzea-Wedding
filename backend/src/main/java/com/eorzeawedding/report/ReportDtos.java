package com.eorzeawedding.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record ReportRequest(
            @NotBlank(message = "신고 사유를 선택해 주세요.")
            @Pattern(regexp = "spam|abuse|privacy|other", message = "신고 사유가 올바르지 않습니다.")
            String reason,
            @Size(max = 300, message = "내용은 300자 이하로 적어 주세요.") String detail) {
    }

    public record ActionRequest(
            @NotBlank(message = "처리 방법을 선택해 주세요.")
            @Pattern(regexp = "dismiss|hide_entry|delete_entry|block_invitation|unblock_invitation",
                    message = "처리 방법이 올바르지 않습니다.")
            String action) {
    }

    /** 운영자가 보는 신고. entry 는 방명록 신고이고 글이 아직 남아 있을 때만 있다. */
    public record AdminReport(Long id, String kind, String reason, String detail, Instant createdAt,
                              Long weddingId, String slug, String title, String visibility, boolean blocked,
                              Entry entry) {

        public record Entry(Long id, String authorName, String world, String content, String visibility) {
        }
    }
}
