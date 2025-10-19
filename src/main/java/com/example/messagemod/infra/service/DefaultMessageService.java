package com.example.messagemod.infra.service;

import com.example.messagemod.domain.MessageService;
import com.example.messagemod.domain.RateLimiter;
import com.example.messagemod.infra.db.HibernateMessageRepository;
import com.example.messagemod.infra.time.Clock;
import com.example.messagemod.proto.MessageProto;

import java.util.UUID;

public final class DefaultMessageService implements MessageService {
    private final RateLimiter limiter;
    private final HibernateMessageRepository repo;
    private final Clock clock;

    public DefaultMessageService(RateLimiter limiter, HibernateMessageRepository repo, Clock clock) {
        this.limiter = limiter; this.repo = repo; this.clock = clock;
    }

    @Override
    public Result handle(UUID playerId, byte[] payload) {
        if (!limiter.tryAcquire(playerId, clock.now())) {
            return Result.fail(Reason.RATE_LIMITED);
        }
        final String raw;
        try {
            raw = MessageProto.Message.parseFrom(payload).getText();
        } catch (Exception e) {
            return Result.fail(Reason.INVALID_PROTOBUF);
        }
        String t = raw.trim();
        if (t.isEmpty()) return Result.fail(Reason.EMPTY);
        if (t.length() > 256) t = t.substring(0, 256);

        repo.saveAsync(playerId, t).exceptionally(ex -> null);
        return Result.ok();
    }
}
