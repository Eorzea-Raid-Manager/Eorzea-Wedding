package com.eorzeawedding.auth;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** 청첩장 공개와 멤버 초대는 이메일 인증을 마친 계정만 할 수 있다. */
@Component
public class EmailVerificationGuard {

    private final UserRepository users;
    private final boolean required;

    public EmailVerificationGuard(UserRepository users,
                                  @Value("${app.verification.required:true}") boolean required) {
        this.users = users;
        this.required = required;
    }

    public void require(Long userId) {
        if (!required) {
            return;
        }
        boolean verified = users.findById(userId).map(u -> u.isEmailVerified()).orElse(false);
        if (!verified) {
            throw new ApiException(HttpStatus.FORBIDDEN, "email_not_verified", "이메일 인증 후 사용할 수 있습니다.");
        }
    }
}
