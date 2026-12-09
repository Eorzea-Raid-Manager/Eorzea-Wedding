package com.eorzeawedding.auth;

import com.eorzeawedding.auth.AuthDtos.LoginRequest;
import com.eorzeawedding.auth.AuthDtos.RegisterRequest;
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

    public AuthController(AuthService authService, AuthCookies cookies, ClientIpResolver clientIp) {
        this.authService = authService;
        this.cookies = cookies;
        this.clientIp = clientIp;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest http) {
        User user = authService.register(request.email(), request.password(), request.nickname(),
                request.world(), clientIp.resolve(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(user));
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
        return new UserResponse(user.getId(), user.getEmail(), user.getNickname(), user.getWorld());
    }
}
