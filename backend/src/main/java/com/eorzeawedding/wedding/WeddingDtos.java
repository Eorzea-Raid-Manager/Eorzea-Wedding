package com.eorzeawedding.wedding;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class WeddingDtos {

    private WeddingDtos() {
    }

    /** 생성과 수정에 같이 쓴다. 수정은 이 값 전체로 바꾼다(비운 항목은 지워진다). */
    public record WeddingRequest(
            @NotBlank(message = "웨딩 이름을 입력해 주세요.")
            @Size(max = 100, message = "웨딩 이름은 100자 이하로 입력해 주세요.")
            String title,
            @Size(max = 50, message = "신랑 캐릭터 이름이 너무 깁니다.") String groomCharacter,
            @Size(max = 50, message = "신부 캐릭터 이름이 너무 깁니다.") String brideCharacter,
            @Size(max = 30, message = "서버 이름이 너무 깁니다.") String world,
            Instant ceremonyDate,
            @Size(max = 200, message = "장소가 너무 깁니다.") String ceremonyLocation) {
    }

    public record WeddingResponse(
            Long id,
            String title,
            String groomCharacter,
            String brideCharacter,
            String world,
            Instant ceremonyDate,
            String ceremonyLocation,
            String status,
            Instant completedAt,
            /** 이 시각 이후에 사진이 삭제된다. 완료 처리 전이거나 이미 지웠으면 비어 있다. */
            Instant photosExpireAt,
            /** 보관 기간이 지나 사진을 지운 시각. */
            Instant photosPurgedAt,
            String myRole,
            String myPermission) {

        static WeddingResponse of(Wedding w, WeddingMember me) {
            return new WeddingResponse(w.getId(), w.getTitle(), w.getGroomCharacter(), w.getBrideCharacter(),
                    w.getWorld(), w.getCeremonyDate(), w.getCeremonyLocation(), w.getStatus(),
                    w.getCompletedAt(),
                    w.getPhotosPurgedAt() == null ? PhotoRetention.expiresAt(w.getCompletedAt()) : null,
                    w.getPhotosPurgedAt(), me.getRole(), me.getPermission().value());
        }
    }
}
