package com.eorzeawedding.invitation;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/**
 * 사용자가 바꿀 수 있는 디자인 값. 임의 색상이나 CSS는 받지 않는다.
 */
public record InvitationCustomization(
        String templateId,
        String themePreset,
        String fontChoice,
        @NotNull Boolean decorationOn) {

    @AssertTrue(message = "지원하지 않는 템플릿입니다.")
    public boolean isTemplateAllowed() {
        return InvitationOptions.isTemplate(templateId);
    }

    @AssertTrue(message = "지원하지 않는 색 프리셋입니다.")
    public boolean isThemePresetAllowed() {
        return InvitationOptions.isThemePreset(themePreset);
    }

    @AssertTrue(message = "지원하지 않는 글꼴입니다.")
    public boolean isFontChoiceAllowed() {
        return InvitationOptions.isFontChoice(fontChoice);
    }
}
