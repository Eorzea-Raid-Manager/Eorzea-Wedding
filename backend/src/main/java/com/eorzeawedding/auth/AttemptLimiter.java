package com.eorzeawedding.auth;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 로그인 실패와 가입 시도를 센다. 정해진 시간(기본 10분) 안에 한도를 넘으면 막는다.
 * 서버 한 대의 메모리로만 세므로 인스턴스가 여러 개이면 각각 따로 센다. (초기 단계의 최소 방어)
 */
@Component
public class AttemptLimiter {

    private static final int CLEANUP_AT = 10_000;

    private final long windowMillis;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public AttemptLimiter(@Value("${app.throttle.window:10m}") Duration window) {
        this.windowMillis = window.toMillis();
    }

    /** 최근 시간 안에 이 키로 기록된 횟수가 max 이상이면 true. */
    public boolean isBlocked(String key, int max) {
        Deque<Long> queue = hits.get(key);
        if (queue == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        synchronized (queue) {
            prune(queue, now);
            return queue.size() >= max;
        }
    }

    public void record(String key) {
        long now = System.currentTimeMillis();
        if (hits.size() > CLEANUP_AT) {
            hits.values().removeIf(q -> {
                synchronized (q) {
                    return q.isEmpty() || now - q.peekLast() > windowMillis;
                }
            });
        }
        Deque<Long> queue = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (queue) {
            prune(queue, now);
            queue.addLast(now);
        }
    }

    public void clear(String key) {
        hits.remove(key);
    }

    private void prune(Deque<Long> queue, long now) {
        while (!queue.isEmpty() && now - queue.peekFirst() > windowMillis) {
            queue.pollFirst();
        }
    }
}
