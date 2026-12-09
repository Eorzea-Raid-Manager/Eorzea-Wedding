package com.eorzeawedding.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record ReasonRequest(
            @NotBlank(message = "사유를 적어 주세요.")
            @Size(max = 200, message = "사유는 200자 이하로 적어 주세요.") String reason) {
    }

    public record BanReleaseRequest(
            @NotBlank(message = "이메일을 입력해 주세요.")
            @Size(max = 255, message = "이메일이 너무 깁니다.") String email,
            @NotBlank(message = "사유를 적어 주세요.")
            @Size(max = 200, message = "사유는 200자 이하로 적어 주세요.") String reason) {
    }

    public record Overview(long users, long usersLast7Days, long suspendedUsers, long invitations,
                           long publicInvitations, long blockedInvitations, long openReports,
                           long newReportsLast24h) {
    }

    public record AdminUser(Long id, String email, String nickname, String world, Instant createdAt,
                            boolean emailVerified, boolean google, boolean hasPassword, boolean suspended,
                            Instant suspendedAt, String suspendReason, long weddingCount, boolean admin) {
    }

    public record AdminInvitation(Long weddingId, String slug, String title, String visibility, boolean blocked,
                                  Instant publishedAt, Long ownerId, String ownerNickname, long guestbookCount) {
    }

    public record AdminLog(Long id, Long adminId, String action, String targetType, Long targetId, String detail,
                           Instant createdAt) {
    }

    public record PageOf<T>(List<T> items, int page, boolean hasNext) {
    }
}
