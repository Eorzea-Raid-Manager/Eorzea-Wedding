package com.eorzeawedding.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "이메일을 입력해 주세요.")
            @Email(message = "이메일 형식이 올바르지 않습니다.")
            @Size(max = 255, message = "이메일이 너무 깁니다.")
            String email,
            @NotBlank(message = "비밀번호를 입력해 주세요.")
            @Size(min = 8, max = 72, message = "비밀번호는 8자 이상 72자 이하로 입력해 주세요.")
            String password,
            @NotBlank(message = "닉네임을 입력해 주세요.")
            @Size(min = 2, max = 20, message = "닉네임은 2자 이상 20자 이하로 입력해 주세요.")
            String nickname,
            @Size(max = 30, message = "서버 이름은 30자 이하로 입력해 주세요.")
            String world,
            @AssertTrue(message = "이용약관과 개인정보 처리방침에 동의해 주세요.")
            boolean agreedToTerms) {
    }

    public record LoginRequest(
            @NotBlank(message = "이메일을 입력해 주세요.") String email,
            @NotBlank(message = "비밀번호를 입력해 주세요.") String password) {
    }

    public record UserResponse(Long id, String email, String nickname, String world, boolean emailVerified,
                               boolean hasPassword, boolean replyNotify, boolean sheetNotify) {
    }

    public record TokenRequest(@NotBlank(message = "링크가 올바르지 않습니다.") String token) {
    }

    public record PasswordResetRequest(
            @NotBlank(message = "이메일을 입력해 주세요.")
            @Email(message = "이메일 형식이 올바르지 않습니다.")
            String email) {
    }

    public record PasswordResetConfirm(
            @NotBlank(message = "링크가 올바르지 않습니다.") String token,
            @NotBlank(message = "비밀번호를 입력해 주세요.")
            @Size(min = 8, max = 72, message = "비밀번호는 8자 이상 72자 이하로 입력해 주세요.")
            String newPassword) {
    }

    public record ProfileRequest(
            @NotBlank(message = "닉네임을 입력해 주세요.")
            @Size(min = 2, max = 20, message = "닉네임은 2자 이상 20자 이하로 입력해 주세요.")
            String nickname,
            @Size(max = 30, message = "서버 이름은 30자 이하로 입력해 주세요.")
            String world) {
    }

    public record NotificationRequest(Boolean replyNotify, Boolean sheetNotify) {
    }

    public record PasswordChangeRequest(
            @NotBlank(message = "현재 비밀번호를 입력해 주세요.") String currentPassword,
            @NotBlank(message = "새 비밀번호를 입력해 주세요.")
            @Size(min = 8, max = 72, message = "비밀번호는 8자 이상 72자 이하로 입력해 주세요.")
            String newPassword) {
    }

    public record WithdrawRequest(@NotBlank(message = "비밀번호를 입력해 주세요.") String password) {
    }
}
