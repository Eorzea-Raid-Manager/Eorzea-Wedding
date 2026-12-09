package com.eorzeawedding.invitation;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/invitation")
public class InvitationOptionsController {

    public record OptionsResponse(
            List<String> templates,
            List<String> themePresets,
            List<String> fontChoices,
            List<String> introStyles,
            List<String> motionStyles,
            List<String> musicTracks) {
    }

    @GetMapping("/options")
    public OptionsResponse options() {
        return new OptionsResponse(
                InvitationOptions.TEMPLATE_IDS,
                InvitationOptions.THEME_PRESETS,
                InvitationOptions.FONT_CHOICES,
                InvitationOptions.INTRO_STYLES,
                InvitationOptions.MOTION_STYLES,
                InvitationOptions.MUSIC_TRACKS);
    }

    /** 저장 기능이 붙기 전, 값 검증만 확인하는 용도. */
    @PostMapping("/validate")
    public Map<String, Boolean> validate(@Valid @RequestBody InvitationCustomization body) {
        return Map.of("valid", true);
    }
}
