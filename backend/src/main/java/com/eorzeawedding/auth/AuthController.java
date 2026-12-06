package com.eorzeawedding.auth;

import com.eorzeawedding.auth.AuthDtos.LoginRequest;
import com.eorzeawedding.auth.AuthDtos.RegisterRequest;
import com.eorzeawedding.auth.AuthDtos.UserResponse;
import com.eorzeawedding.user.User;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String REFRESH_PATH = "/api/auth";

    private final AuthService authService;
    private final AuthProperties props;

    public AuthController(AuthService authService, AuthProperties props) {
        this.authService = authService;
        this.props = props;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.email(), request.password(), request.nickname());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(user));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        return withCookies(authService.login(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<UserResponse> refresh(
            @CookieValue(name = SecurityConfig.REFRESH_COOKIE, required = false) String refreshToken) {
        return withCookies(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = SecurityConfig.REFRESH_COOKIE, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie(SecurityConfig.ACCESS_COOKIE, "", "/", Duration.ZERO).toString())
                .header(HttpHeaders.SET_COOKIE, cookie(SecurityConfig.REFRESH_COOKIE, "", REFRESH_PATH, Duration.ZERO).toString())
                .build();
    }

    private ResponseEntity<UserResponse> withCookies(AuthService.AuthResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        cookie(SecurityConfig.ACCESS_COOKIE, result.accessToken(), "/", props.accessTtl()).toString())
                .header(HttpHeaders.SET_COOKIE,
                        cookie(SecurityConfig.REFRESH_COOKIE, result.refreshToken(), REFRESH_PATH, props.refreshTtl()).toString())
                .body(toResponse(result.user()));
    }

    private ResponseCookie cookie(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build();
    }

    static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getNickname());
    }
}
