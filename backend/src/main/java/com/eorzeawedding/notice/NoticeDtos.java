package com.eorzeawedding.notice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class NoticeDtos {

    private NoticeDtos() {
    }

    public record NoticeRequest(
            @NotBlank(message = "공지 종류를 선택해 주세요.")
            @Pattern(regexp = "notice|update|maintenance", message = "공지 종류가 올바르지 않습니다.") String kind,
            @NotBlank(message = "제목을 적어 주세요.")
            @Size(max = 100, message = "제목은 100자 이하로 적어 주세요.") String title,
            @NotBlank(message = "내용을 적어 주세요.")
            @Size(max = 5000, message = "내용은 5000자 이하로 적어 주세요.") String body,
            boolean pinned) {
    }

    /** 목록용. 본문은 담지 않는다. */
    public record NoticeSummary(Long id, String kind, String title, boolean pinned, Instant createdAt) {
    }

    public record NoticeView(Long id, String kind, String title, String body, boolean pinned, Instant createdAt,
                             Instant updatedAt) {
    }
}
