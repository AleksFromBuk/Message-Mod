package com.example.messagemod.infra.time;

import java.time.Instant;

public interface Clock {
    Instant now();
}
