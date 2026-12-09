package com.eorzeawedding.notify;

import com.eorzeawedding.wedding.WeddingAccess;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 예약 호출(Cloud Scheduler)이 헤더 X-Cron-Secret 으로 보낸 비밀 값을 확인한다. 사진 보관 삭제와 같은 값(CRON_SECRET)을 쓴다.
 * 비밀 값이 비어 있으면 기능이 꺼져 있고, 틀린 값에도 똑같이 404 로 답해 이 주소가 있는지 알리지 않는다.
 */
@Component
public class CronGuard {

    private final byte[] secret;

    public CronGuard(@Value("${app.retention.cron-secret:}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public void require(String given) {
        boolean ok = secret.length > 0 && given != null
                && MessageDigest.isEqual(secret, given.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw WeddingAccess.notFound();
        }
    }
}
