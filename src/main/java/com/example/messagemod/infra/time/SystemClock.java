package com.example.messagemod.infra.time;

import java.time.Instant;

public final class SystemClock implements Clock {
    @Override
    public Instant now() {
        return Instant.now();
    }
}
