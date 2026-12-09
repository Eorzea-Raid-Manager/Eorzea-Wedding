package com.eorzeawedding.auth;

import java.time.Duration;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** 로그인 쿠키(액세스·갱신)를 만들고 지우는 곳. 로그인, 로그아웃, 회원 탈퇴가 같은 설정을 쓴다. */
@Component
public class AuthCookies {

    /** 갱신 토큰은 인증 API 에만 보낸다. */
    public static final String REFRESH_PATH = "/api/auth";

    private final AuthProperties props;

    public AuthCookies(AuthProperties props) {
        this.props = props;
    }

    public String access(String token) {
        return build(SecurityConfig.ACCESS_COOKIE, token, "/", props.accessTtl());
    }

    public String refresh(String token) {
        return build(SecurityConfig.REFRESH_COOKIE, token, REFRESH_PATH, props.refreshTtl());
    }

    public String clearAccess() {
        return build(SecurityConfig.ACCESS_COOKIE, "", "/", Duration.ZERO);
    }

    public String clearRefresh() {
        return build(SecurityConfig.REFRESH_COOKIE, "", REFRESH_PATH, Duration.ZERO);
    }

    private String build(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
