package com.eorzeawedding.user;

import com.eorzeawedding.auth.AttemptLimiter;
import com.eorzeawedding.auth.AuthService;
import com.eorzeawedding.auth.EmailTokenRepository;
import com.eorzeawedding.auth.RefreshTokenRepository;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.image.ImageService;
import com.eorzeawedding.oauth.UserIdentityRepository;
import com.eorzeawedding.sheet.SheetService;
import com.eorzeawedding.image.InvitationImageRepository;
import com.eorzeawedding.member.WeddingInviteRepository;
import com.eorzeawedding.wedding.Wedding;
import com.eorzeawedding.wedding.WeddingMemberRepository;
import com.eorzeawedding.wedding.WeddingRepository;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원 탈퇴.
 * 내가 만든 웨딩은 청첩장, 회신, 방명록, 사진 파일까지 모두 지운다. (되돌릴 수 없다)
 * 다른 사람이 만든 웨딩에서는 내 멤버 기록만 지우고, 내가 올린 사진은 그 웨딩에 남긴다.
 */
@Service
public class AccountService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final EmailTokenRepository emailTokens;
    private final UserIdentityRepository identities;
    private final WeddingRepository weddings;
    private final WeddingMemberRepository members;
    private final ImageService images;
    private final InvitationImageRepository imageRows;
    private final WeddingInviteRepository invites;
    private final SheetService sheetService;
    private final com.eorzeawedding.gallery.GalleryService galleryService;
    private final com.eorzeawedding.inquiry.InquiryService inquiryService;
    private final PasswordEncoder passwordEncoder;
    private final AttemptLimiter limiter;
    private final int maxWrongPasswords;

    public AccountService(UserRepository users, RefreshTokenRepository refreshTokens, EmailTokenRepository emailTokens,
                          UserIdentityRepository identities, WeddingRepository weddings,
                          WeddingMemberRepository members, ImageService images,
                          InvitationImageRepository imageRows, WeddingInviteRepository invites,
                          SheetService sheetService, com.eorzeawedding.gallery.GalleryService galleryService,
                          com.eorzeawedding.inquiry.InquiryService inquiryService,
                          PasswordEncoder passwordEncoder, AttemptLimiter limiter,
                          @Value("${app.throttle.login-per-pair:5}") int maxWrongPasswords) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.emailTokens = emailTokens;
        this.identities = identities;
        this.weddings = weddings;
        this.members = members;
        this.images = images;
        this.imageRows = imageRows;
        this.invites = invites;
        this.sheetService = sheetService;
        this.galleryService = galleryService;
        this.inquiryService = inquiryService;
        this.passwordEncoder = passwordEncoder;
        this.limiter = limiter;
        this.maxWrongPasswords = maxWrongPasswords;
    }

    /**
     * 로그인한 상태에서 비밀번호를 바꾼다. 현재 비밀번호를 다시 확인하고, 바꾸면 모든 기기의 로그인을 끊는다.
     * (호출한 쪽이 새 로그인 쿠키를 발급해 지금 쓰는 기기만 이어 간다)
     */
    @Transactional
    public User changePassword(Long userId, String currentPassword, String newPassword) {
        String key = "change-password|" + userId;
        if (limiter.isBlocked(key, maxWrongPasswords)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_attempts",
                    "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.");
        }
        User user = users.findById(userId).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요."));
        if (!user.hasPassword()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "no_password",
                    "비밀번호 없이 가입한 계정입니다. 로그인 화면의 '비밀번호 재설정'으로 비밀번호를 만들 수 있습니다.");
        }
        if (newPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "비밀번호가 너무 깁니다.");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            limiter.record(key);
            throw new ApiException(HttpStatus.FORBIDDEN, "wrong_password", "현재 비밀번호가 올바르지 않습니다.");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "same_password", "현재 비밀번호와 다른 비밀번호를 입력해 주세요.");
        }
        user.changePassword(passwordEncoder.encode(newPassword));
        // 아래 일괄 갱신은 영속성 컨텍스트를 비우므로, 바뀐 내용을 먼저 DB 에 반영한다.
        users.flush();
        refreshTokens.revokeAllForUser(userId, java.time.Instant.now());
        limiter.clear(key);
        return user;
    }

    /** 닉네임과 서버를 바꾼다. 서버는 비워 둘 수 있다. */
    @Transactional
    public User updateProfile(Long userId, String nickname, String world) {
        User user = users.findById(userId).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요."));
        user.changeProfile(nickname.trim(), AuthService.blankToNull(world));
        return user;
    }

    /** 메일 알림을 켜거나 끈다. 값을 보낸 항목만 바꾼다. */
    @Transactional
    public User setNotifications(Long userId, Boolean replyNotify, Boolean sheetNotify) {
        User user = users.findById(userId).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요."));
        if (replyNotify != null) {
            user.setReplyNotify(replyNotify);
        }
        if (sheetNotify != null) {
            user.setSheetNotify(sheetNotify);
        }
        return user;
    }

    @Transactional
    public void withdraw(Long userId, String password) {
        // 로그인 중인 사람이어도 비밀번호를 다시 확인한다. (자리를 비운 사이에 계정이 지워지는 일을 막는다)
        String key = "withdraw|" + userId;
        if (limiter.isBlocked(key, maxWrongPasswords)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_attempts",
                    "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.");
        }
        User user = users.findById(userId).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요."));
        // 비밀번호가 없는 소셜 계정은 가입한 이메일 주소를 직접 입력해 확인한다.
        boolean confirmed = user.hasPassword()
                ? passwordEncoder.matches(password, user.getPasswordHash())
                : password.trim().equalsIgnoreCase(user.getEmail());
        if (!confirmed) {
            limiter.record(key);
            throw new ApiException(HttpStatus.FORBIDDEN, "wrong_password", "비밀번호가 올바르지 않습니다.");
        }

        deleteAccount(userId);
        limiter.clear(key);
    }

    /**
     * 비밀번호 확인 없이 계정과 데이터를 지운다. 본인 탈퇴와 운영자의 강제 탈퇴가 함께 쓴다.
     * 함께 편집 중인 웨딩이 있으면 지우지 않고 막는다.
     */
    @Transactional
    public void deleteAccount(Long userId) {
        // 함께 쓰는 웨딩을 말없이 지우면 배우자의 청첩장까지 사라진다. 먼저 정리하도록 막는다.
        List<Wedding> owned = weddings.findAllByOwnerId(userId);
        for (Wedding wedding : owned) {
            if (members.countByWeddingId(wedding.getId()) > 1) {
                throw new ApiException(HttpStatus.CONFLICT, "shared_wedding",
                        "함께 편집 중인 웨딩 '" + wedding.getTitle() + "'이(가) 있습니다. "
                                + "멤버를 내보내거나 웨딩을 삭제한 뒤 탈퇴해 주세요.");
            }
        }

        for (Wedding wedding : owned) {
            images.retainOnly(wedding.getId(), Set.of());
            weddings.delete(wedding);
        }
        members.deleteAllForUser(userId);
        imageRows.clearUploader(userId);
        invites.clearCreator(userId);
        invites.clearUsedBy(userId);
        sheetService.deleteAllOf(userId);
        galleryService.deleteAllOf(userId);
        inquiryService.deleteAllOf(userId);
        refreshTokens.deleteAllForUser(userId);
        emailTokens.deleteAllForUser(userId);
        identities.deleteAllForUser(userId);
        users.deleteById(userId);
    }
}
