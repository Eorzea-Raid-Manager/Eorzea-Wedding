package com.eorzeawedding.invitation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class InvitationDtos {

    public static final String SLUG_PATTERN = "^[a-z0-9][a-z0-9-]{2,59}$";

    private InvitationDtos() {
    }

    /** 청첩장 저장 요청. 템플릿, 색, 글꼴은 서버의 허용 목록으로 다시 검증한다. */
    public record InvitationRequest(
            @NotBlank(message = "템플릿을 선택해 주세요.") String templateId,
            @NotBlank(message = "색 프리셋을 선택해 주세요.") String themePreset,
            @NotBlank(message = "글꼴을 선택해 주세요.") String fontChoice,
            @NotNull(message = "장식 사용 여부를 지정해 주세요.") Boolean decorationOn,
            @NotBlank(message = "제목을 입력해 주세요.")
            @Size(max = 100, message = "제목은 100자 이하로 입력해 주세요.")
            String title,
            @Size(max = 2000, message = "소개가 너무 깁니다.") String introduction,
            @Valid InvitationContent content,
            @Pattern(regexp = SLUG_PATTERN, message = "주소는 영문 소문자, 숫자, 하이픈으로 3~60자여야 합니다.")
            String slug,
            /** 비어 있으면 지금 값을 그대로 둔다. */
            String introStyle,
            String motionStyle,
            String musicTrack) {
    }

    public record PublishRequest(
            @NotBlank(message = "공개 범위를 선택해 주세요.")
            @Pattern(regexp = "link|public", message = "공개 범위는 link 또는 public 이어야 합니다.")
            String visibility) {
    }

    /** 편집하는 사람이 보는 응답. */
    public record InvitationResponse(
            Long id,
            Long weddingId,
            String slug,
            String templateId,
            String themePreset,
            String fontChoice,
            boolean decorationOn,
            String introStyle,
            String motionStyle,
            String musicTrack,
            String title,
            String introduction,
            InvitationContent content,
            String visibility,
            Instant publishedAt) {

        static InvitationResponse of(Invitation i) {
            return new InvitationResponse(i.getId(), i.getWeddingId(), i.getSlug(), i.getTemplateId(),
                    i.getThemePreset(), i.getFontChoice(), i.isDecorationOn(), i.getIntroStyle(),
                    i.getMotionStyle(), i.getMusicTrack(), i.getTitle(), i.getIntroduction(), i.getContent(),
                    i.getVisibility(), i.getPublishedAt());
        }
    }

    /** 하객이 보는 응답. 내부 id 와 웨딩 정보는 내보내지 않는다. */
    public record PublicInvitationResponse(
            String slug,
            String templateId,
            String themePreset,
            String fontChoice,
            boolean decorationOn,
            String introStyle,
            String motionStyle,
            String musicTrack,
            String title,
            String introduction,
            InvitationContent content) {

        static PublicInvitationResponse of(Invitation i) {
            return new PublicInvitationResponse(i.getSlug(), i.getTemplateId(), i.getThemePreset(),
                    i.getFontChoice(), i.isDecorationOn(), i.getIntroStyle(), i.getMotionStyle(), i.getMusicTrack(),
                    i.getTitle(), i.getIntroduction(), i.getContent());
        }
    }
}
