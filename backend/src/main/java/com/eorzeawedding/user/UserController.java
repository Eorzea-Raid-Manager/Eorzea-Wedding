package com.eorzeawedding.user;

import com.eorzeawedding.auth.AuthDtos.UserResponse;
import com.eorzeawedding.auth.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        User user = authService.currentUser(Long.valueOf(jwt.getSubject()));
        return new UserResponse(user.getId(), user.getEmail(), user.getNickname());
    }
}
