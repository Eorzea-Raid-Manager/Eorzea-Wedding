package com.eorzeawedding.auth;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.user.EmailBanService;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** 지금 시행 중인 이용약관·개인정보 처리방침의 날짜. 내용을 바꾸면 프론트(legal.ts)의 날짜와 함께 바꾼다. */
    public static final String TERMS_VERSION = "2026-12-10";

    /** BCrypt 는 72바이트를 넘는 비밀번호를 처리하지 못한다. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties props;
    private final AttemptLimiter limiter;
    private final EmailBanService emailBan;
    private final int loginPerPair;
    private final int loginPerEmail;
    private final int loginPerIp;
    private final int registerPerIp;
    /** 없는 이메일로 로그인할 때도 해시 비교 시간을 비슷하게 맞추기 위한 값. */
    private final String dummyHash;

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens, TokenService tokens,
                       PasswordEncoder passwordEncoder, AuthProperties props, AttemptLimiter limiter,
                       EmailBanService emailBan,
                       @Value("${app.throttle.login-per-pair:5}") int loginPerPair,
                       @Value("${app.throttle.login-per-email:15}") int loginPerEmail,
                       @Value("${app.throttle.login-per-ip:30}") int loginPerIp,
                       @Value("${app.throttle.register-per-ip:10}") int registerPerIp) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
        this.limiter = limiter;
        this.emailBan = emailBan;
        this.loginPerPair = loginPerPair;
        this.loginPerEmail = loginPerEmail;
        this.loginPerIp = loginPerIp;
        this.registerPerIp = registerPerIp;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    public record AuthResult(User user, String accessToken, String refreshToken) {
    }

    @Transactional
    public User register(String email, String password, String nickname, String world, String ip) {
        String registerKey = "register|" + ip;
        if (limiter.isBlocked(registerKey, registerPerIp)) {
            throw tooManyAttempts();
        }
        limiter.record(registerKey);
        String normalized = normalize(email);
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "비밀번호가 너무 깁니다.");
        }
        if (users.existsByEmail(normalized)) {
            throw emailTaken();
        }
        emailBan.requireNotBanned(normalized);
        try {
            return users.saveAndFlush(new User(normalized, passwordEncoder.encode(password), nickname.trim(),
                    blankToNull(world), Instant.now(), TERMS_VERSION));
        } catch (DataIntegrityViolationException e) {
            throw emailTaken();
        }
    }

    @Transactional
    public AuthResult login(String email, String password, String ip) {
        String normalized = normalize(email);
        // 같은 곳에서 같은 계정, 여러 곳에서 같은 계정, 한 곳에서 여러 계정. 세 방향을 모두 센다.
        // 없는 이메일도 똑같이 세어서, 응답만으로 가입 여부를 알아내지 못하게 한다.
        String pairKey = "login|" + ip + "|" + normalized;
        String emailKey = "login-email|" + normalized;
        String ipKey = "login-ip|" + ip;
        if (limiter.isBlocked(pairKey, loginPerPair)
                || limiter.isBlocked(emailKey, loginPerEmail)
                || limiter.isBlocked(ipKey, loginPerIp)) {
            throw tooManyAttempts();
        }
        User user = users.findByEmail(normalized).orElse(null);
        // 비밀번호가 없는 계정(소셜 전용)도 없는 이메일과 똑같이 시간을 맞춘다.
        String hash = user != null && user.hasPassword() ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(password, hash);
        if (user == null || !user.hasPassword() || !matches) {
            limiter.record(pairKey);
            limiter.record(emailKey);
            limiter.record(ipKey);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials",
                    "이메일 또는 비밀번호가 올바르지 않습니다.");
        }
        limiter.clear(pairKey);
        return issue(user);
    }

    /** 갱신 토큰은 한 번만 쓸 수 있다. 이미 쓴 토큰이 다시 오면 탈취로 보고 모든 토큰을 폐기한다. */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidSession();
        }
        Instant now = Instant.now();
        RefreshToken stored = refreshTokens.findByTokenHash(tokens.hash(rawRefreshToken))
                .orElseThrow(AuthService::invalidSession);
        if (stored.getRevokedAt() != null) {
            refreshTokens.revokeAllForUser(stored.getUserId(), now);
            throw invalidSession();
        }
        if (!stored.getExpiresAt().isAfter(now)) {
            throw invalidSession();
        }
        stored.revoke(now);
        User user = users.findById(stored.getUserId()).orElseThrow(AuthService::invalidSession);
        return issue(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        Instant now = Instant.now();
        refreshTokens.findByTokenHash(tokens.hash(rawRefreshToken)).ifPresent(t -> t.revoke(now));
    }

    @Transactional(readOnly = true)
    public User currentUser(Long userId) {
        User user = users.findById(userId).orElseThrow(AuthService::invalidSession);
        if (user.isSuspended()) {
            throw invalidSession();
        }
        return user;
    }

    /** 이미 본인 확인을 마친 사용자(소셜 로그인)에게 로그인 토큰을 발급한다. */
    @Transactional
    public AuthResult loginAs(User user) {
        return issue(user);
    }

    private AuthResult issue(User user) {
        if (user.isSuspended()) {
            throw suspended();
        }
        Instant now = Instant.now();
        String refreshValue = tokens.createRefreshTokenValue();
        refreshTokens.save(new RefreshToken(user.getId(), tokens.hash(refreshValue), now.plus(props.refreshTtl())));
        return new AuthResult(user, tokens.createAccessToken(user.getId(), now), refreshValue);
    }

    /** 서버 이름은 비어 있으면 저장하지 않는다. */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException tooManyAttempts() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_attempts",
                "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.");
    }

    public static ApiException suspended() {
        return new ApiException(HttpStatus.FORBIDDEN, "account_suspended",
                "운영 정책에 따라 이용이 정지된 계정입니다. 문의처로 연락해 주세요.");
    }

    private static ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT, "email_taken", "이미 가입된 이메일입니다.");
    }

    private static ApiException invalidSession() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요.");
    }
}
