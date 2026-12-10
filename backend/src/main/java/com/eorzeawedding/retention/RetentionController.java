package com.eorzeawedding.retention;

import com.eorzeawedding.inquiry.InquiryService;
import com.eorzeawedding.wedding.WeddingAccess;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * 정해 둔 비밀 값(CRON_SECRET)을 헤더로 보낸 호출만 받는다. 로그인이 아니라 Cloud Scheduler 같은 예약 호출용이다.
 * 비밀 값이 비어 있으면 기능이 꺼져 있고, 틀린 값에도 똑같이 404 로 답해 이 주소가 있는지 알리지 않는다.
 */
@RestController
public class RetentionController {

    private final PhotoRetentionRunner runner;
    private final InquiryService inquiries;
    private final byte[] secret;

    public RetentionController(PhotoRetentionRunner runner, InquiryService inquiries, @Value("${app.retention.cron-secret:}") String secret) {
        this.runner = runner;
        this.inquiries = inquiries;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/api/internal/retention/purge")
    public PhotoRetentionRunner.Result purge(@RequestHeader(value = "X-Cron-Secret", required = false) String given) {
        boolean ok = secret.length > 0 && given != null
                && MessageDigest.isEqual(secret, given.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw WeddingAccess.notFound();
        }
        Instant now = Instant.now();
        // 처리 완료 뒤 1년이 지난 문의도 같은 예약 호출에서 함께 지운다. (결과 모양은 그대로 둔다)
        inquiries.purgeResolved(now);
        return runner.runOnce(now);
    }
}
