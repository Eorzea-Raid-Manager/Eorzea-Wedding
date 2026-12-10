package com.eorzeawedding.inquiry;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class InquiryDtos {

    private InquiryDtos() {
    }

    public record CreateRequest(
            @NotBlank(message = "문의 종류를 선택해 주세요.")
            @Pattern(regexp = "use|bug|account|rights|other", message = "문의 종류가 올바르지 않습니다.")
            String category,
            @Size(max = 254, message = "이메일이 너무 깁니다.") String email,
            @NotBlank(message = "제목을 적어 주세요.")
            @Size(max = 100, message = "제목은 100자 이하로 적어 주세요.") String subject,
            @NotBlank(message = "문의 내용을 적어 주세요.")
            @Size(max = 2000, message = "내용은 2000자 이하로 적어 주세요.") String body) {
    }

    public record MessageRequest(
            @NotBlank(message = "내용을 적어 주세요.")
            @Size(max = 2000, message = "내용은 2000자 이하로 적어 주세요.") String body) {
    }

    public record Created(Long id, String accessToken) {
    }

    public record Message(String sender, String body, Instant createdAt) {
    }

    /** 문의한 사람이 보는 문의. 이메일과 운영자 메모는 담지 않는다. */
    public record InquiryView(Long id, String category, String subject, String status, Instant createdAt,
                              Instant updatedAt, boolean canReply, List<Message> messages) {
    }

    public record InquirySummary(Long id, String category, String subject, String status, Instant createdAt,
                                 Instant updatedAt) {
    }

    public record AdminInquiry(Long id, Long userId, String email, String category, String subject, String status,
                               String adminNote, Instant createdAt, Instant updatedAt, List<Message> messages) {
    }

    public record AdminUpdateRequest(
            @NotBlank(message = "상태를 선택해 주세요.")
            @Pattern(regexp = "open|answered|done", message = "상태가 올바르지 않습니다.") String status,
            @Size(max = 500, message = "메모는 500자 이하로 적어 주세요.") String note) {
    }
}
