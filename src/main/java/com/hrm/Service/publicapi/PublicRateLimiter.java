package com.hrm.Service.publicapi;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Rate limit đơn giản in-memory cho POST /applications (không cần dependency mới). */
@Component
public class PublicRateLimiter {
    private static final int MAX_REQUESTS = 5;
    private static final long WINDOW_SECONDS = 60;

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();

    public boolean allow(String key) {
        long now = Instant.now().getEpochSecond();
        Deque<Instant> bucket = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && now - bucket.peekFirst().getEpochSecond() >= WINDOW_SECONDS) bucket.pollFirst();
            if (bucket.size() >= MAX_REQUESTS) return false;
            bucket.addLast(Instant.ofEpochSecond(now));
            return true;
        }
    }

    /** Dọn rác để tránh leak bộ nhớ; gọi định kỳ hoặc sau mỗi request. */
    public void evictOldEntries() {
        long now = Instant.now().getEpochSecond();
        hits.entrySet().removeIf(entry -> {
            Deque<Instant> bucket = entry.getValue();
            synchronized (bucket) {
                while (!bucket.isEmpty() && now - bucket.peekFirst().getEpochSecond() >= WINDOW_SECONDS) bucket.pollFirst();
                return bucket.isEmpty();
            }
        });
    }
}
