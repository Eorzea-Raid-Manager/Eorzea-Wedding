package com.eorzeawedding.rsvp;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 같은 사람이 같은 청첩장에 짧은 시간에 회신을 반복해서 보내는 것을 막는다.
 * 서버 한 대의 메모리로만 세므로, 인스턴스가 여러 개이면 각각 따로 센다. (초기 단계의 최소 방어)
 */
@Component
public class RsvpRateLimiter {

    private static final int CLEANUP_AT = 10_000;

    private final int maxPerWindow;
    private final long windowMillis;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public RsvpRateLimiter(@Value("${app.rsvp.max-per-window:5}") int maxPerWindow,
                           @Value("${app.rsvp.window:10m}") Duration window) {
        this.maxPerWindow = maxPerWindow;
        this.windowMillis = window.toMillis();
    }

    /** 허용되면 기록하고 true, 한도를 넘으면 false. */
    public boolean tryAcquire(String key) {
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
            while (!queue.isEmpty() && now - queue.peekFirst() > windowMillis) {
                queue.pollFirst();
            }
            if (queue.size() >= maxPerWindow) {
                return false;
            }
            queue.addLast(now);
            return true;
        }
    }
}
