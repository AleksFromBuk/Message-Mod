package com.example.messagemod.infra.rate;

import com.example.messagemod.domain.RateLimiter;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryRateLimiter implements RateLimiter {
    private final long windowMs;
    private final long ttlMs;
    private final ConcurrentHashMap<UUID, Long> last = new ConcurrentHashMap<>();

    public InMemoryRateLimiter(long windowMs, long ttlMs) {
        this.windowMs = windowMs;
        this.ttlMs = ttlMs;
    }

    @Override
    public boolean tryAcquire(UUID id, Instant now) {
        long n = now.toEpochMilli();
        long prev = last.getOrDefault(id, 0L);
        if (n - prev < windowMs) return false;
        last.put(id, n);
        return true;
    }

    @Override
    public void sweep(Instant now) {
        long cutoff = now.toEpochMilli() - ttlMs;
        last.entrySet().removeIf(e -> e.getValue() < cutoff);
    }
}
