package com.eorzeawedding.wedding;

import java.time.Duration;
import java.time.Instant;

/** 예식 완료 처리 후 사진을 보관하는 기간. 개인정보 처리방침·이용약관의 '180일'과 같은 값이다. */
public final class PhotoRetention {

    public static final int DAYS = 180;

    private PhotoRetention() {
    }

    public static Instant expiresAt(Instant completedAt) {
        return completedAt == null ? null : completedAt.plus(Duration.ofDays(DAYS));
    }
}
