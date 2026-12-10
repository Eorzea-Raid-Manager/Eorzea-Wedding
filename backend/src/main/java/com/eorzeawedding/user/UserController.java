package com.eorzeawedding.user;

import com.eorzeawedding.auth.AuthCookies;
import com.eorzeawedding.auth.AuthDtos.NotificationRequest;
import com.eorzeawedding.auth.AuthDtos.PasswordChangeRequest;
import com.eorzeawedding.auth.AuthDtos.ProfileRequest;
import com.eorzeawedding.auth.AuthDtos.UserResponse;
import com.eorzeawedding.auth.AuthDtos.WithdrawRequest;
import com.eorzeawedding.auth.AuthService;
import com.eorzeawedding.auth.EmailTokenService;
import com.eorzeawedding.auth.Principals;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;
    private final AccountService accountService;
    private final AuthCookies cookies;
    private final EmailTokenService emailTokens;

    public UserController(AuthService authService, AccountService accountService, AuthCookies cookies,
                          EmailTokenService emailTokens) {
        this.emailTokens = emailTokens;
        this.authService = authService;
        this.accountService = accountService;
        this.cookies = cookies;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        User user = authService.currentUser(Principals.userId(jwt));
        return toResponse(user);
    }

    @PatchMapping("/me")
    public UserResponse updateProfile(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileRequest request) {
        return toResponse(accountService.updateProfile(Principals.userId(jwt), request.nickname(), request.world()));
    }

    @PatchMapping("/me/notifications")
    public UserResponse updateNotifications(@AuthenticationPrincipal Jwt jwt,
                                            @RequestBody NotificationRequest request) {
        return toResponse(accountService.setNotifications(Principals.userId(jwt), request.replyNotify(), request.sheetNotify()));
    }

    private static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getNickname(), user.getWorld(),
                user.isEmailVerified(), user.hasPassword(), user.isReplyNotify(), user.isSheetNotify());
    }

    /** 비밀번호를 바꾸고, 지금 쓰는 기기만 새 로그인으로 이어 준다. 다른 기기는 로그아웃된다. */
    @PostMapping("/me/password")
    public ResponseEntity<UserResponse> changePassword(@AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody PasswordChangeRequest request) {
        User user = accountService.changePassword(Principals.userId(jwt), request.currentPassword(),
                request.newPassword());
        AuthService.AuthResult session = authService.loginAs(user);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.access(session.accessToken()))
                .header(HttpHeaders.SET_COOKIE, cookies.refresh(session.refreshToken()))
                .body(toResponse(session.user()));
    }

    /** 인증 메일을 다시 보낸다. */
    @PostMapping("/me/verification/resend")
    public ResponseEntity<Void> resendVerification(@AuthenticationPrincipal Jwt jwt) {
        emailTokens.resendVerification(Principals.userId(jwt));
        return ResponseEntity.noContent().build();
    }

    /** 회원 탈퇴. 비밀번호를 다시 받고, 끝나면 로그인 쿠키도 함께 지운다. */
    @PostMapping("/me/withdraw")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody WithdrawRequest request) {
        accountService.withdraw(Principals.userId(jwt), request.password());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clearAccess())
                .header(HttpHeaders.SET_COOKIE, cookies.clearRefresh())
                .build();
    }
}
