package com.eorzeawedding.user;

import com.eorzeawedding.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 강제 탈퇴된 이메일의 재가입을 막는다. 이메일 원문 대신 해시만 저장한다. */
@Service
public class EmailBanService {

    private final BannedEmailRepository banned;

    public EmailBanService(BannedEmailRepository banned) {
        this.banned = banned;
    }

    @Transactional
    public void ban(String email) {
        String hash = hash(email);
        if (!banned.existsById(hash)) {
            banned.save(new BannedEmail(hash));
        }
    }

    /** 차단을 푼다. 차단되어 있던 이메일이면 true. */
    @Transactional
    public boolean release(String email) {
        String hash = hash(email);
        if (!banned.existsById(hash)) {
            return false;
        }
        banned.deleteById(hash);
        return true;
    }

    @Transactional(readOnly = true)
    public boolean isBanned(String email) {
        return banned.existsById(hash(email));
    }

    /** 가입 전에 부른다. 차단된 이메일이면 가입을 막는다. */
    @Transactional(readOnly = true)
    public void requireNotBanned(String email) {
        if (isBanned(email)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "email_banned",
                    "이 이메일로는 가입할 수 없습니다. 문의처로 연락해 주세요.");
        }
    }

    static String hash(String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
