package com.eorzeawedding.retention;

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
    private final byte[] secret;

    public RetentionController(PhotoRetentionRunner runner, @Value("${app.retention.cron-secret:}") String secret) {
        this.runner = runner;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/api/internal/retention/purge")
    public PhotoRetentionRunner.Result purge(@RequestHeader(value = "X-Cron-Secret", required = false) String given) {
        boolean ok = secret.length > 0 && given != null
                && MessageDigest.isEqual(secret, given.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw WeddingAccess.notFound();
        }
        return runner.runOnce(Instant.now());
    }
}
