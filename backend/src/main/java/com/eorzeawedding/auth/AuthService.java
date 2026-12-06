package com.eorzeawedding.auth;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** BCrypt 는 72바이트를 넘는 비밀번호를 처리하지 못한다. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties props;
    /** 없는 이메일로 로그인할 때도 해시 비교 시간을 비슷하게 맞추기 위한 값. */
    private final String dummyHash;

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens, TokenService tokens,
                       PasswordEncoder passwordEncoder, AuthProperties props) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    public record AuthResult(User user, String accessToken, String refreshToken) {
    }

    @Transactional
    public User register(String email, String password, String nickname) {
        String normalized = normalize(email);
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "비밀번호가 너무 깁니다.");
        }
        if (users.existsByEmail(normalized)) {
            throw emailTaken();
        }
        try {
            return users.saveAndFlush(new User(normalized, passwordEncoder.encode(password), nickname.trim()));
        } catch (DataIntegrityViolationException e) {
            throw emailTaken();
        }
    }

    @Transactional
    public AuthResult login(String email, String password) {
        User user = users.findByEmail(normalize(email)).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(password, hash);
        if (user == null || !matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials",
                    "이메일 또는 비밀번호가 올바르지 않습니다.");
        }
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
        return users.findById(userId).orElseThrow(AuthService::invalidSession);
    }

    private AuthResult issue(User user) {
        Instant now = Instant.now();
        String refreshValue = tokens.createRefreshTokenValue();
        refreshTokens.save(new RefreshToken(user.getId(), tokens.hash(refreshValue), now.plus(props.refreshTtl())));
        return new AuthResult(user, tokens.createAccessToken(user.getId(), now), refreshValue);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT, "email_taken", "이미 가입된 이메일입니다.");
    }

    private static ApiException invalidSession() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "invalid_session", "다시 로그인해 주세요.");
    }
}
