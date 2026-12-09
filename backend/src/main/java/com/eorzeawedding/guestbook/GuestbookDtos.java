package com.eorzeawedding.guestbook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class GuestbookDtos {

    private GuestbookDtos() {
    }

    public record GuestbookRequest(
            @NotBlank(message = "캐릭터명을 입력해 주세요.")
            @Size(max = 50, message = "캐릭터명은 50자 이하로 입력해 주세요.")
            String authorName,
            @Size(max = 30, message = "서버 이름이 너무 깁니다.") String world,
            @NotBlank(message = "내용을 입력해 주세요.")
            @Size(max = 300, message = "방명록은 300자 이하로 남겨 주세요.")
            String content) {
    }

    public record VisibilityRequest(
            @NotBlank(message = "공개 여부를 선택해 주세요.")
            @Pattern(regexp = "visible|hidden", message = "공개 여부가 올바르지 않습니다.")
            String visibility) {
    }

    /** 하객이 보는 글. id 는 신고할 글을 가리키는 데만 쓴다. 신고는 이 청첩장의 글인지 서버가 다시 확인한다. */
    public record PublicEntry(Long id, String authorName, String world, String content, Instant createdAt) {

        static PublicEntry of(GuestbookEntry e) {
            return new PublicEntry(e.getId(), e.getAuthorName(), e.getWorld(), e.getContent(), e.getCreatedAt());
        }
    }

    /** 커플이 관리하는 글. 숨긴 글도 포함한다. */
    public record OwnerEntry(Long id, String authorName, String world, String content, String visibility,
                             Instant createdAt, int reportCount) {

        /** reportCount 는 아직 처리되지 않은 신고 건수. */
        static OwnerEntry of(GuestbookEntry e, int reportCount) {
            return new OwnerEntry(e.getId(), e.getAuthorName(), e.getWorld(), e.getContent(), e.getVisibility(),
                    e.getCreatedAt(), reportCount);
        }
    }
}
