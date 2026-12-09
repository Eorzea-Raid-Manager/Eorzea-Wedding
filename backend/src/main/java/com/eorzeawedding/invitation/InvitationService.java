package com.eorzeawedding.invitation;

import com.eorzeawedding.auth.EmailVerificationGuard;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.image.ImageService;
import com.eorzeawedding.image.InvitationImageRepository;
import com.eorzeawedding.invitation.InvitationDtos.InvitationRequest;
import com.eorzeawedding.invitation.InvitationDtos.InvitationResponse;
import com.eorzeawedding.invitation.InvitationDtos.PublicInvitationResponse;
import com.eorzeawedding.invitation.InvitationDtos.PublishRequest;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.WeddingAccess;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvitationService {

    private static final String SLUG_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int SLUG_RANDOM_LENGTH = 8;

    private final InvitationRepository invitations;
    private final WeddingAccess access;
    private final InvitationImageRepository images;
    private final ImageService imageService;
    private final EmailVerificationGuard verification;
    private final SecureRandom random = new SecureRandom();

    public InvitationService(InvitationRepository invitations, WeddingAccess access,
                             InvitationImageRepository images, ImageService imageService,
                             EmailVerificationGuard verification) {
        this.verification = verification;
        this.invitations = invitations;
        this.access = access;
        this.images = images;
        this.imageService = imageService;
    }

    /** 웨딩의 청첩장을 저장한다. 없으면 만들고, 있으면 바꾼다. */
    @Transactional
    public InvitationResponse save(Long userId, Long weddingId, InvitationRequest req) {
        access.require(userId, weddingId, Permission.WRITE);
        validateOptions(req);
        Set<String> usedImages = validateImages(weddingId, req.content());

        Invitation invitation = invitations.findByWeddingId(weddingId)
                .orElseGet(() -> new Invitation(weddingId, newSlug(req.slug())));
        if (invitation.getId() != null && req.slug() != null && !req.slug().equals(invitation.getSlug())) {
            changeSlug(invitation, req.slug());
        }
        invitation.edit(req.templateId(), req.themePreset(), req.fontChoice(), req.decorationOn(),
                req.title().trim(), blankToNull(req.introduction()),
                req.content() != null ? req.content() : InvitationContent.empty());
        invitation.changeEffects(
                req.introStyle() != null ? req.introStyle() : invitation.getIntroStyle(),
                req.motionStyle() != null ? req.motionStyle() : invitation.getMotionStyle());
        invitation.changeMusic(req.musicTrack() != null ? req.musicTrack() : invitation.getMusicTrack());
        Invitation saved = invitations.save(invitation);
        imageService.retainOnly(weddingId, usedImages);
        return InvitationResponse.of(saved);
    }

    @Transactional(readOnly = true)
    public InvitationResponse get(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        return InvitationResponse.of(find(weddingId));
    }

    @Transactional
    public InvitationResponse publish(Long userId, Long weddingId, PublishRequest req) {
        access.require(userId, weddingId, Permission.MANAGE);
        verification.require(userId);
        Invitation invitation = find(weddingId);
        if (invitation.isBlocked()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "invitation_blocked",
                    "신고가 접수되어 운영자가 공개를 막은 청첩장입니다. 문의처로 연락해 주세요.");
        }
        invitation.publish(req.visibility(), Instant.now());
        return InvitationResponse.of(invitation);
    }

    @Transactional
    public InvitationResponse unpublish(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.MANAGE);
        Invitation invitation = find(weddingId);
        invitation.unpublish();
        return InvitationResponse.of(invitation);
    }

    /** 공개 주소로 청첩장을 본다. 비공개 청첩장은 없는 것처럼 404 를 돌려준다. */
    @Transactional(readOnly = true)
    public PublicInvitationResponse getPublic(String slug) {
        Invitation invitation = invitations.findBySlug(slug).orElseThrow(WeddingAccess::notFound);
        if (invitation.isPrivate()) {
            throw WeddingAccess.notFound();
        }
        return PublicInvitationResponse.of(invitation);
    }

    private Invitation find(Long weddingId) {
        return invitations.findByWeddingId(weddingId).orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "no_invitation", "아직 청첩장을 만들지 않았습니다."));
    }

    private void validateOptions(InvitationRequest req) {
        if (!InvitationOptions.isTemplate(req.templateId())) {
            throw invalid("지원하지 않는 템플릿입니다.");
        }
        if (!InvitationOptions.isThemePreset(req.themePreset())) {
            throw invalid("지원하지 않는 색 프리셋입니다.");
        }
        if (!InvitationOptions.isFontChoice(req.fontChoice())) {
            throw invalid("지원하지 않는 글꼴입니다.");
        }
        if (req.introStyle() != null && !InvitationOptions.isIntroStyle(req.introStyle())) {
            throw invalid("지원하지 않는 첫 화면 연출입니다.");
        }
        if (req.motionStyle() != null && !InvitationOptions.isMotionStyle(req.motionStyle())) {
            throw invalid("지원하지 않는 스크롤 연출입니다.");
        }
        if (req.musicTrack() != null && !InvitationOptions.isMusicTrack(req.musicTrack())) {
            throw invalid("지원하지 않는 배경음악입니다.");
        }
    }

    /** 청첩장에 넣은 사진은 이 웨딩에 올린 것만 허용한다. 다른 웨딩의 사진 주소를 끼워 넣을 수 없다. */
    private Set<String> validateImages(Long weddingId, InvitationContent content) {
        Set<String> keys = new HashSet<>();
        if (content == null) {
            return keys;
        }
        if (content.coverImage() != null) {
            keys.add(content.coverImage().substring(ImageService.URL_PREFIX.length()));
        }
        if (content.photos() != null) {
            content.photos().forEach(url -> keys.add(url.substring(ImageService.URL_PREFIX.length())));
        }
        if (content.focus() != null) {
            // 사진 위치는 청첩장에 실제로 쓰는 사진에 대해서만 받는다.
            for (String url : content.focus().keySet()) {
                if (!keys.contains(url.substring(ImageService.URL_PREFIX.length()))) {
                    throw invalid("사용하지 않는 사진의 위치 정보가 들어 있습니다.");
                }
            }
        }
        if (!keys.isEmpty() && images.countByWeddingIdAndObjectKeyIn(weddingId, keys) != keys.size()) {
            throw invalid("이 청첩장에 올리지 않은 사진이 들어 있습니다.");
        }
        return keys;
    }

    /** 이미 공유한 링크가 끊기지 않도록, 공개 중에는 주소를 바꾸지 못하게 한다. */
    private void changeSlug(Invitation invitation, String slug) {
        if (!invitation.isPrivate()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "slug_locked", "공개 중에는 주소를 바꿀 수 없습니다.");
        }
        if (invitations.existsBySlug(slug)) {
            throw slugTaken();
        }
        invitation.changeSlug(slug);
    }

    private String newSlug(String requested) {
        if (requested != null) {
            if (invitations.existsBySlug(requested)) {
                throw slugTaken();
            }
            return requested;
        }
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("wd-");
            for (int i = 0; i < SLUG_RANDOM_LENGTH; i++) {
                sb.append(SLUG_CHARS.charAt(random.nextInt(SLUG_CHARS.length())));
            }
            String candidate = sb.toString();
            if (!invitations.existsBySlug(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("청첩장 주소를 만들지 못했습니다.");
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    private static ApiException slugTaken() {
        return new ApiException(HttpStatus.CONFLICT, "slug_taken", "이미 사용 중인 주소입니다.");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
