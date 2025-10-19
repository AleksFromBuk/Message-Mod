package com.example.messagemod.domain;

import java.time.Instant;
import java.util.UUID;

public interface RateLimiter {
    boolean tryAcquire(UUID id, Instant now);
    void sweep(Instant now);
}
