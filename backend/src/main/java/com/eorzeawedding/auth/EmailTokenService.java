package com.eorzeawedding.auth;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 이메일 인증과 비밀번호 재설정. 메일에 담는 링크의 토큰을 만들고 확인한다. */
@Service
public class EmailTokenService {

    /** 서비스 이름. 메일 제목에 쓴다. 이름을 바꿀 때는 환경 변수 BRAND_NAME 만 바꾼다. */
    @Value("${app.brand-name:EORZEA WEDDING}")
    private String brand = "EORZEA WEDDING";

    private static final Logger log = LoggerFactory.getLogger(EmailTokenService.class);
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final EmailTokenRepository emailTokens;
    private final RefreshTokenRepository refreshTokens;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final MailSender mail;
    private final AttemptLimiter limiter;
    private final String siteUrl;
    private final Duration verifyTtl;
    private final Duration resetTtl;
    private final int mailMax;

    public EmailTokenService(UserRepository users, EmailTokenRepository emailTokens,
                             RefreshTokenRepository refreshTokens, TokenService tokens,
                             PasswordEncoder passwordEncoder, MailSender mail, AttemptLimiter limiter,
                             @Value("${app.site-url}") String siteUrl,
                             @Value("${app.email-token.verify-ttl:24h}") Duration verifyTtl,
                             @Value("${app.email-token.reset-ttl:1h}") Duration resetTtl,
                             @Value("${app.throttle.mail-per-window:3}") int mailMax) {
        this.users = users;
        this.emailTokens = emailTokens;
        this.refreshTokens = refreshTokens;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mail = mail;
        this.limiter = limiter;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
        this.verifyTtl = verifyTtl;
        this.resetTtl = resetTtl;
        this.mailMax = mailMax;
    }

    /**
     * 가입 직후 호출한다. 메일이 실패해도 가입은 이미 끝났으므로 예외를 밖으로 던지지 않는다.
     * sendVerification 은 같은 클래스 안에서 부르면 트랜잭션이 걸리지 않으므로(프록시를 거치지 않음)
     * 여기서 트랜잭션을 연다. 이게 없으면 기존 인증 링크 삭제 쿼리가 실패해 가입 메일이 나가지 않는다.
     */
    @Transactional(noRollbackFor = RuntimeException.class)
    public void sendVerificationQuietly(User user) {
        try {
            sendVerification(user);
        } catch (RuntimeException e) {
            log.warn("인증 메일을 보내지 못했습니다. userId={}", user.getId(), e);
        }
    }

    /** 인증 메일 다시 보내기. 이미 인증했으면 아무것도 하지 않는다. */
    @Transactional
    public void resendVerification(Long userId) {
        User user = users.findById(userId).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요."));
        if (user.isEmailVerified()) {
            return;
        }
        String key = "verify-resend|" + userId;
        if (limiter.isBlocked(key, mailMax)) {
            throw tooMany();
        }
        limiter.record(key);
        try {
            sendVerification(user);
        } catch (RuntimeException e) {
            log.warn("인증 메일을 보내지 못했습니다. userId={}", userId, e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "mail_failed",
                    "메일을 보내지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }

    @Transactional
    public void sendVerification(User user) {
        String raw = tokens.createRefreshTokenValue();
        emailTokens.deleteByUserAndPurpose(user.getId(), EmailToken.VERIFY);
        emailTokens.save(new EmailToken(user.getId(), EmailToken.VERIFY, tokens.hash(raw),
                Instant.now().plus(verifyTtl)));
        mail.send(user.getEmail(), "[" + brand + "] 이메일 인증",
                brand + " 가입을 완료하려면 아래 링크를 열어 주세요.\n"
                        + "링크는 " + hours(verifyTtl) + "시간 동안 쓸 수 있습니다.\n\n"
                        + siteUrl + "/verify-email?token=" + raw + "\n\n"
                        + "직접 가입하지 않았다면 이 메일은 무시하셔도 됩니다.");
    }

    @Transactional
    public void verify(String raw) {
        Instant now = Instant.now();
        EmailToken token = consume(raw, EmailToken.VERIFY, now);
        User user = users.findById(token.getUserId()).orElseThrow(EmailTokenService::invalidToken);
        user.markEmailVerified(now);
    }

    /** 비밀번호 재설정 메일 요청. 가입된 이메일인지와 상관없이 같은 응답을 주고, 요청 횟수는 똑같이 센다. */
    @Transactional
    public void requestReset(String email, String ip) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        String ipKey = "reset-ip|" + ip;
        String emailKey = "reset-email|" + normalized;
        if (limiter.isBlocked(ipKey, mailMax * 3) || limiter.isBlocked(emailKey, mailMax)) {
            throw tooMany();
        }
        limiter.record(ipKey);
        limiter.record(emailKey);
        User user = users.findByEmail(normalized).orElse(null);
        if (user == null) {
            return;
        }
        try {
            String raw = tokens.createRefreshTokenValue();
            emailTokens.deleteByUserAndPurpose(user.getId(), EmailToken.RESET);
            emailTokens.save(new EmailToken(user.getId(), EmailToken.RESET, tokens.hash(raw),
                    Instant.now().plus(resetTtl)));
            mail.send(user.getEmail(), "[" + brand + "] 비밀번호 재설정",
                    "비밀번호를 다시 정하려면 아래 링크를 열어 주세요.\n"
                            + "링크는 " + (resetTtl.toMinutes() >= 60 ? hours(resetTtl) + "시간" : resetTtl.toMinutes() + "분")
                            + " 동안 한 번만 쓸 수 있습니다.\n\n"
                            + siteUrl + "/reset-password?token=" + raw + "\n\n"
                            + "요청하지 않았다면 이 메일은 무시하셔도 됩니다. 비밀번호는 바뀌지 않습니다.");
        } catch (RuntimeException e) {
            // 실패를 알려 주면 가입 여부가 드러나므로 응답은 같게 두고 로그만 남긴다.
            log.warn("재설정 메일을 보내지 못했습니다. userId={}", user.getId(), e);
        }
    }

    @Transactional
    public void confirmReset(String raw, String newPassword) {
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "비밀번호가 너무 깁니다.");
        }
        Instant now = Instant.now();
        EmailToken token = consume(raw, EmailToken.RESET, now);
        User user = users.findById(token.getUserId()).orElseThrow(EmailTokenService::invalidToken);
        user.changePassword(passwordEncoder.encode(newPassword));
        // 메일 링크를 연 것이므로 이메일 소유도 확인된 셈이다.
        user.markEmailVerified(now);
        // 아래 일괄 갱신은 영속성 컨텍스트를 비우므로, 바뀐 내용을 먼저 DB 에 반영한다.
        users.flush();
        // 비밀번호를 바꾸면 이미 로그인된 기기는 모두 로그아웃한다.
        refreshTokens.revokeAllForUser(user.getId(), now);
    }

    private EmailToken consume(String raw, String purpose, Instant now) {
        EmailToken token = emailTokens.findByTokenHash(tokens.hash(raw)).orElseThrow(EmailTokenService::invalidToken);
        if (!token.getPurpose().equals(purpose) || token.getUsedAt() != null || !token.getExpiresAt().isAfter(now)) {
            throw invalidToken();
        }
        token.markUsed(now);
        return token;
    }

    private static long hours(Duration d) {
        return Math.max(1, d.toHours());
    }

    private static ApiException invalidToken() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_token",
                "링크가 올바르지 않거나 만료되었습니다. 다시 요청해 주세요.");
    }

    private static ApiException tooMany() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_attempts",
                "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.");
    }
}
