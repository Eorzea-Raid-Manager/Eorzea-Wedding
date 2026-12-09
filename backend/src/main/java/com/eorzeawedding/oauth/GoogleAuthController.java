package com.eorzeawedding.oauth;

import com.eorzeawedding.auth.AttemptLimiter;
import com.eorzeawedding.auth.AuthCookies;
import com.eorzeawedding.auth.AuthService;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.common.ClientIpResolver;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Google 로그인. 브라우저가 /start 로 들어오면 Google 로 보내고, 돌아오는 /callback 에서 로그인 쿠키를 심은 뒤
 * 화면으로 돌려보낸다. 진행 상태(state, PKCE 검증값)는 10분짜리 HttpOnly 쿠키에 담는다.
 */
@RestController
@RequestMapping("/api/auth")
public class GoogleAuthController {

    private static final Logger log = LoggerFactory.getLogger(GoogleAuthController.class);
    static final String FLOW_COOKIE = "oauth_google";
    private static final String FLOW_PATH = "/api/auth/google";
    private static final Duration FLOW_TTL = Duration.ofMinutes(10);

    private final GoogleOAuthClient google;
    private final SocialLoginService social;
    private final AuthCookies cookies;
    private final ClientIpResolver clientIp;
    private final AttemptLimiter limiter;
    private final String siteUrl;
    private final boolean cookieSecure;
    private final int maxPerIp;
    private final SecureRandom random = new SecureRandom();

    public GoogleAuthController(GoogleOAuthClient google, SocialLoginService social, AuthCookies cookies,
                                ClientIpResolver clientIp, AttemptLimiter limiter,
                                @Value("${app.site-url}") String siteUrl,
                                @Value("${app.auth.cookie-secure:true}") boolean cookieSecure,
                                @Value("${app.throttle.login-per-ip:30}") int maxPerIp) {
        this.google = google;
        this.social = social;
        this.cookies = cookies;
        this.clientIp = clientIp;
        this.limiter = limiter;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
        this.cookieSecure = cookieSecure;
        this.maxPerIp = maxPerIp;
    }

    /** 화면이 어떤 로그인 버튼을 보여 줄지 알아내는 데 쓴다. */
    @GetMapping("/providers")
    public Map<String, Boolean> providers() {
        return Map.of("google", google.enabled());
    }

    @GetMapping("/google/start")
    public ResponseEntity<Void> start(@RequestParam(defaultValue = "login") String mode,
                                      @RequestParam(required = false) String agree,
                                      @RequestParam(required = false) String next) {
        if (!google.enabled()) {
            return redirect("/login?error=google_disabled", null);
        }
        boolean signup = "signup".equals(mode);
        if (signup && !"1".equals(agree)) {
            return redirect("/signup?error=agree_required", null);
        }
        String state = randomToken();
        String verifier = randomToken();
        String flow = String.join(".", state, verifier, signup ? "signup" : "login", encode(safeNext(next)));
        String url = google.authorizeUrl(state, challenge(verifier), callbackUrl());
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, url)
                .header(HttpHeaders.SET_COOKIE, flowCookie(flow, FLOW_TTL))
                .build();
    }

    @GetMapping("/google/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error,
                                         HttpServletRequest http) {
        String[] flow = readFlow(http);
        String clear = flowCookie("", Duration.ZERO);
        if (flow == null || state == null || !state.equals(flow[0])) {
            return redirect("/login?error=google_failed", clear);
        }
        boolean signup = "signup".equals(flow[2]);
        String failPath = signup ? "/signup" : "/login";
        if (error != null || code == null || code.isBlank()) {
            return redirect(failPath + "?error=google_cancelled", clear);
        }
        String ipKey = "oauth|" + clientIp.resolve(http);
        if (limiter.isBlocked(ipKey, maxPerIp)) {
            return redirect(failPath + "?error=too_many", clear);
        }
        limiter.record(ipKey);
        try {
            GoogleProfile profile = google.exchange(code, flow[1], callbackUrl());
            AuthService.AuthResult result = social.loginWithGoogle(profile, signup);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.LOCATION, decode(flow[3]))
                    .header(HttpHeaders.SET_COOKIE, clear)
                    .header(HttpHeaders.SET_COOKIE, cookies.access(result.accessToken()))
                    .header(HttpHeaders.SET_COOKIE, cookies.refresh(result.refreshToken()))
                    .build();
        } catch (ApiException e) {
            return redirect(failPath + "?error=" + e.code(), clear);
        } catch (RuntimeException e) {
            log.warn("Google 로그인에 실패했습니다.", e);
            return redirect(failPath + "?error=google_failed", clear);
        }
    }

    private String callbackUrl() {
        return siteUrl + "/api/auth/google/callback";
    }

    private ResponseEntity<Void> redirect(String path, String setCookie) {
        ResponseEntity.BodyBuilder b = ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, path);
        if (setCookie != null) {
            b.header(HttpHeaders.SET_COOKIE, setCookie);
        }
        return b.build();
    }

    private String flowCookie(String value, Duration maxAge) {
        return ResponseCookie.from(FLOW_COOKIE, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path(FLOW_PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }

    private static String[] readFlow(HttpServletRequest http) {
        Cookie[] all = http.getCookies();
        if (all == null) {
            return null;
        }
        for (Cookie c : all) {
            if (FLOW_COOKIE.equals(c.getName())) {
                String[] parts = c.getValue().split("\\.");
                return parts.length == 4 ? parts : null;
            }
        }
        return null;
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String challenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 이 사이트 안의 경로만 돌아갈 곳으로 쓴다. (외부 주소로 보내는 공격 방지) */
    static String safeNext(String value) {
        if (value == null || !value.startsWith("/") || value.startsWith("//") || value.contains("\\")) {
            return "/";
        }
        return value;
    }

    private static String encode(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String s) {
        return safeNext(new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8));
    }
}
