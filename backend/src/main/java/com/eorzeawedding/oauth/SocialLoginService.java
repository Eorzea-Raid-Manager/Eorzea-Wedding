package com.eorzeawedding.oauth;

import com.eorzeawedding.auth.AuthService;
import com.eorzeawedding.auth.RefreshTokenRepository;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.user.EmailBanService;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 소셜 로그인 결과를 우리 계정과 맞춘다.
 * 1) 이미 연결된 Google 계정이면 그 계정으로 로그인한다.
 * 2) 같은 이메일의 계정이 있으면 연결한다. (Google 이 이메일을 확인해 준 경우에만)
 * 3) 둘 다 아니면 새로 가입시킨다. 약관에 동의하고 시작한 경우(allowSignup)에만 허용한다.
 */
@Service
public class SocialLoginService {

    private static final Logger log = LoggerFactory.getLogger(SocialLoginService.class);

    private final UserRepository users;
    private final UserIdentityRepository identities;
    private final RefreshTokenRepository refreshTokens;
    private final AuthService authService;
    private final EmailBanService emailBan;

    public SocialLoginService(UserRepository users, UserIdentityRepository identities,
                              RefreshTokenRepository refreshTokens, AuthService authService,
                              EmailBanService emailBan) {
        this.users = users;
        this.identities = identities;
        this.refreshTokens = refreshTokens;
        this.authService = authService;
        this.emailBan = emailBan;
    }

    @Transactional
    public AuthService.AuthResult loginWithGoogle(GoogleProfile profile, boolean allowSignup) {
        Instant now = Instant.now();
        var linked = identities.findByProviderAndSubject(UserIdentity.GOOGLE, profile.subject());
        if (linked.isPresent()) {
            User user = users.findById(linked.get().getUserId()).orElseThrow(SocialLoginService::failed);
            return authService.loginAs(user);
        }

        // 이메일 소유가 확인되지 않은 Google 계정으로는 계정을 만들거나 연결하지 않는다.
        if (!profile.emailVerified() || profile.email().isBlank()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "email_unverified",
                    "Google 계정의 이메일이 확인되지 않았습니다.");
        }
        String email = profile.email().trim().toLowerCase(Locale.ROOT);

        User existing = users.findByEmail(email).orElse(null);
        if (existing != null) {
            if (!existing.isEmailVerified()) {
                // 인증되지 않은 채 같은 이메일로 먼저 만들어 둔 계정은 본인이 만든 것이 아닐 수 있다.
                // 그 사람이 알고 있을 비밀번호를 없애고 로그인 기록을 지운다. 비밀번호는 재설정 메일로 다시 만들 수 있다.
                // (일괄 갱신은 영속성 컨텍스트를 비우므로, 먼저 실행하고 계정을 다시 읽어 수정한다)
                refreshTokens.revokeAllForUser(existing.getId(), now);
                existing = users.findById(existing.getId()).orElseThrow(SocialLoginService::failed);
                existing.clearPassword();
                log.info("인증되지 않은 기존 계정에 Google 을 연결하며 비밀번호를 비웠습니다. userId={}", existing.getId());
            }
            existing.markEmailVerified(now);
            identities.save(new UserIdentity(existing.getId(), UserIdentity.GOOGLE, profile.subject()));
            return authService.loginAs(existing);
        }

        if (!allowSignup) {
            throw new ApiException(HttpStatus.NOT_FOUND, "no_account", "가입된 계정이 없습니다.");
        }
        emailBan.requireNotBanned(email);
        try {
            User user = new User(email, null, nickname(profile.name(), email), null, now, AuthService.TERMS_VERSION);
            user.markEmailVerified(now);
            user = users.saveAndFlush(user);
            identities.save(new UserIdentity(user.getId(), UserIdentity.GOOGLE, profile.subject()));
            return authService.loginAs(user);
        } catch (DataIntegrityViolationException e) {
            throw failed();
        }
    }

    /** Google 이름을 닉네임(2~20자)으로 쓴다. 쓸 수 없으면 기본 이름을 준다. 나중에 계정 화면에서 바꿀 수 있다. */
    static String nickname(String name, String email) {
        String base = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        if (base.length() < 2) {
            base = email.substring(0, Math.max(0, email.indexOf('@'))).trim();
        }
        if (base.length() > 20) {
            base = base.substring(0, 20).trim();
        }
        return base.length() < 2 ? "모험가" : base;
    }

    private static ApiException failed() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "social_login_failed", "로그인하지 못했습니다.");
    }
}
