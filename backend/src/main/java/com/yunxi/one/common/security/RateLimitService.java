package com.yunxi.one.common.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RateLimitService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);
    private static final int MAX_LOCAL_KEYS = 10_000;
    private static final DefaultRedisScript<Long> INCREMENT_SCRIPT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then
              redis.call('PEXPIRE', KEYS[1], ARGV[1])
            end
            return count
            """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final ConcurrentHashMap<String, LocalWindow> localWindows = new ConcurrentHashMap<>();
    private final AtomicLong lastFallbackWarning = new AtomicLong();

    public RateLimitService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean tryAcquire(String key, int limit, Duration window) {
        try {
            Long count = redisTemplate.execute(INCREMENT_SCRIPT,
                    List.of("yunxi:rate-limit:" + key), String.valueOf(window.toMillis()));
            return count == null || count <= limit;
        } catch (RuntimeException exception) {
            warnFallback(exception);
            return tryAcquireLocally(key, limit, window);
        }
    }

    public boolean isBlocked(String key, int limit) {
        try {
            String value = redisTemplate.opsForValue().get("yunxi:rate-limit:" + key);
            return value != null && Long.parseLong(value) >= limit;
        } catch (RuntimeException exception) {
            warnFallback(exception);
            LocalWindow local = localWindows.get(key);
            if (local == null || local.expiresAt <= System.currentTimeMillis()) {
                return false;
            }
            return local.count.get() >= limit;
        }
    }

    public void clear(String key) {
        localWindows.remove(key);
        try {
            redisTemplate.delete("yunxi:rate-limit:" + key);
        } catch (RuntimeException exception) {
            warnFallback(exception);
        }
    }

    private boolean tryAcquireLocally(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        if (localWindows.size() >= MAX_LOCAL_KEYS) {
            localWindows.entrySet().removeIf(entry -> entry.getValue().expiresAt <= now);
            if (localWindows.size() >= MAX_LOCAL_KEYS && !localWindows.containsKey(key)) {
                return false;
            }
        }
        LocalWindow current = localWindows.compute(key, (ignored, existing) -> {
            if (existing == null || existing.expiresAt <= now) {
                return new LocalWindow(now + window.toMillis());
            }
            existing.count.incrementAndGet();
            return existing;
        });
        return current.count.get() <= limit;
    }

    private void warnFallback(RuntimeException exception) {
        long now = System.currentTimeMillis();
        long previous = lastFallbackWarning.get();
        if (now - previous >= 60_000 && lastFallbackWarning.compareAndSet(previous, now)) {
            log.warn("Redis rate limiter unavailable; using bounded local fallback: {}", exception.getMessage());
        }
    }

    private static final class LocalWindow {
        private final long expiresAt;
        private final AtomicInteger count = new AtomicInteger(1);

        private LocalWindow(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }
}
