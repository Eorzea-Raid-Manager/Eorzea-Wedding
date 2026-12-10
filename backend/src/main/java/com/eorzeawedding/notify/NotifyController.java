package com.eorzeawedding.notify;

import java.time.Instant;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Cloud Scheduler 가 하루에 한 번 부르는 알림 메일 발송. 로그인이 아니라 비밀 값(X-Cron-Secret)으로 확인한다. */
@RestController
public class NotifyController {

    private final CronGuard guard;
    private final ReportDigestService reportDigest;
    private final ReplyDigestService replyDigest;
    private final SheetDigestService sheetDigest;

    public NotifyController(CronGuard guard, ReportDigestService reportDigest, ReplyDigestService replyDigest,
                            SheetDigestService sheetDigest) {
        this.guard = guard;
        this.reportDigest = reportDigest;
        this.replyDigest = replyDigest;
        this.sheetDigest = sheetDigest;
    }

    @PostMapping("/api/internal/notify/reports")
    public ReportDigestService.Result reports(@RequestHeader(value = "X-Cron-Secret", required = false) String given) {
        guard.require(given);
        return reportDigest.send(Instant.now());
    }

    @PostMapping("/api/internal/notify/responses")
    public ReplyDigestService.Result responses(
            @RequestHeader(value = "X-Cron-Secret", required = false) String given) {
        guard.require(given);
        return replyDigest.send(Instant.now());
    }

    @PostMapping("/api/internal/notify/sheets")
    public SheetDigestService.Result sheets(@RequestHeader(value = "X-Cron-Secret", required = false) String given) {
        guard.require(given);
        return sheetDigest.send(Instant.now());
    }
}
