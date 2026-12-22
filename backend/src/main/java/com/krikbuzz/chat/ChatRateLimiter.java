package com.krikbuzz.chat;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatRateLimiter {

    public static final int MAX_MESSAGES = 5;
    public static final Duration WINDOW = Duration.ofSeconds(60);

    private final Map<Long, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public synchronized boolean tryAcquire(Long userId) {
        return tryAcquire(userId, Instant.now());
    }

    public synchronized boolean tryAcquire(Long userId, Instant now) {
        Deque<Instant> timestamps = buckets.computeIfAbsent(userId, k -> new ArrayDeque<>());
        Instant cutoff = now.minus(WINDOW);
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
            timestamps.pollFirst();
        }
        if (timestamps.size() >= MAX_MESSAGES) {
            return false;
        }
        timestamps.addLast(now);
        return true;
    }

    public synchronized void clear(Long userId) {
        buckets.remove(userId);
    }
}
