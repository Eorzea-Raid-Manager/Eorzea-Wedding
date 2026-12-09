package com.eorzeawedding.retention;

import com.eorzeawedding.wedding.PhotoRetention;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 보관 기간이 지난 웨딩을 찾아 하나씩 정리한다. Cloud Scheduler 가 하루에 한 번 호출한다. */
@Component
public class PhotoRetentionRunner {

    private static final Logger log = LoggerFactory.getLogger(PhotoRetentionRunner.class);

    private final PhotoRetentionService service;

    public PhotoRetentionRunner(PhotoRetentionService service) {
        this.service = service;
    }

    public record Result(int purged, int failed) {
    }

    public Result runOnce(Instant now) {
        Instant cutoff = now.minus(Duration.ofDays(PhotoRetention.DAYS));
        int purged = 0;
        int failed = 0;
        for (Long weddingId : service.expiredWeddingIds(cutoff)) {
            try {
                service.purge(weddingId, now);
                purged++;
            } catch (RuntimeException e) {
                failed++;
                log.error("사진 삭제 실패: weddingId={}", weddingId, e);
            }
        }
        log.info("사진 보관 기간 정리: 삭제={} 실패={}", purged, failed);
        return new Result(purged, failed);
    }
}
