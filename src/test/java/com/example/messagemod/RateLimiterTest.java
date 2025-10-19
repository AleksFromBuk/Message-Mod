package com.example.messagemod;

import com.example.messagemod.infra.rate.InMemoryRateLimiter;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {
    @Test
    void blocksSecondWithinWindow() {
        var rl = new InMemoryRateLimiter(1000, 60000);
        UUID id = UUID.randomUUID();
        Instant t0 = Instant.now();

        boolean ok1 = rl.tryAcquire(id, t0);
        boolean ok2 = rl.tryAcquire(id, t0.plusMillis(200));

        assertThat(ok1).isTrue();
        assertThat(ok2).isFalse();
    }
}
