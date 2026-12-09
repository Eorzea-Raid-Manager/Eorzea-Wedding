package com.eorzeawedding.member;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

public final class MemberDtos {

    private MemberDtos() {
    }

    public record InviteRequest(
            @NotBlank(message = "역할을 선택해 주세요.")
            @Pattern(regexp = "partner|helper", message = "역할이 올바르지 않습니다.") String role,
            @NotBlank(message = "권한을 선택해 주세요.")
            @Pattern(regexp = "read|write", message = "권한이 올바르지 않습니다.") String permission) {
    }

    public record PermissionRequest(
            @NotBlank(message = "권한을 선택해 주세요.")
            @Pattern(regexp = "read|write", message = "권한이 올바르지 않습니다.") String permission) {
    }

    /** 링크 원문(token)은 만들 때 한 번만 돌려준다. 이후에는 다시 볼 수 없다. */
    public record InviteCreated(Long id, String token, String role, String permission, Instant expiresAt) {
    }

    public record PendingInvite(Long id, String role, String permission, Instant createdAt, Instant expiresAt) {

        static PendingInvite of(WeddingInvite i) {
            return new PendingInvite(i.getId(), i.getRole(), i.getPermission(), i.getCreatedAt(), i.getExpiresAt());
        }
    }

    public record MemberResponse(Long userId, String nickname, String role, String permission, boolean me) {
    }

    /** 링크를 연 사람에게 보여 주는 정보. 이미 멤버일 때만 weddingId 를 알려 준다. */
    public record InvitePreview(String weddingTitle, String inviterNickname, String role, String permission,
                                boolean alreadyMember, Long weddingId) {
    }

    public record AcceptResult(Long weddingId, boolean alreadyMember) {
    }
}
