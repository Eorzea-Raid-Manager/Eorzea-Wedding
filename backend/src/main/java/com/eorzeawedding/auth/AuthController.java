package com.eorzeawedding.auth;

import com.eorzeawedding.auth.AuthDtos.LoginRequest;
import com.eorzeawedding.auth.AuthDtos.PasswordResetConfirm;
import com.eorzeawedding.auth.AuthDtos.PasswordResetRequest;
import com.eorzeawedding.auth.AuthDtos.RegisterRequest;
import com.eorzeawedding.auth.AuthDtos.TokenRequest;
import com.eorzeawedding.auth.AuthDtos.UserResponse;
import com.eorzeawedding.common.ClientIpResolver;
import com.eorzeawedding.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookies cookies;
    private final ClientIpResolver clientIp;
    private final EmailTokenService emailTokens;

    public AuthController(AuthService authService, AuthCookies cookies, ClientIpResolver clientIp,
                          EmailTokenService emailTokens) {
        this.authService = authService;
        this.emailTokens = emailTokens;
        this.cookies = cookies;
        this.clientIp = clientIp;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest http) {
        User user = authService.register(request.email(), request.password(), request.nickname(),
                request.world(), clientIp.resolve(http));
        emailTokens.sendVerificationQuietly(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(user));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody TokenRequest request) {
        emailTokens.verify(request.token());
        return ResponseEntity.noContent().build();
    }

    /** 가입 여부와 상관없이 항상 204 를 돌려준다. */
    @PostMapping("/password-reset/request")
    public ResponseEntity<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request,
                                                     HttpServletRequest http) {
        emailTokens.requestReset(request.email(), clientIp.resolve(http));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Void> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirm request) {
        emailTokens.confirmReset(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return withCookies(authService.login(request.email(), request.password(), clientIp.resolve(http)));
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
                .header(HttpHeaders.SET_COOKIE, cookies.clearAccess())
                .header(HttpHeaders.SET_COOKIE, cookies.clearRefresh())
                .build();
    }

    private ResponseEntity<UserResponse> withCookies(AuthService.AuthResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.access(result.accessToken()))
                .header(HttpHeaders.SET_COOKIE, cookies.refresh(result.refreshToken()))
                .body(toResponse(result.user()));
    }

    static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getNickname(), user.getWorld(),
                user.isEmailVerified(), user.hasPassword(), user.isReplyNotify(), user.isSheetNotify());
    }
}
