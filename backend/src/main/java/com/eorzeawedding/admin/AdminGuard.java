package com.eorzeawedding.admin;

import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.user.UserRepository;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * 운영자만 지나간다. 운영자는 환경 변수 ADMIN_EMAILS(쉼표로 구분)에 적은 이메일의 계정이고,
 * 이메일 인증을 마친 계정이어야 한다. (같은 이메일로 먼저 가입해 두는 방식을 막는다)
 * 목록이 비어 있으면 운영자가 없다.
 */
@Component
public class AdminGuard {

    private final UserRepository users;
    private final Set<String> adminEmails;

    public AdminGuard(UserRepository users, @Value("${app.admin.emails:}") String emails) {
        this.users = users;
        this.adminEmails = Arrays.stream(emails.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** 운영자 이메일 목록. 알림 메일을 보낼 때 쓴다. */
    public Set<String> emails() {
        return adminEmails;
    }

    public boolean isAdminEmail(String email) {
        return email != null && adminEmails.contains(email.trim().toLowerCase(Locale.ROOT));
    }

    public void require(Long userId) {
        boolean ok = !adminEmails.isEmpty() && users.findById(userId)
                .filter(u -> u.isEmailVerified() && adminEmails.contains(u.getEmail()))
                .isPresent();
        if (!ok) {
            // 운영자 화면이 있는지조차 알리지 않는다.
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "찾을 수 없습니다.");
        }
    }
}
