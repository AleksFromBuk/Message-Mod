package com.example.messagemod;

import com.example.messagemod.domain.MessageService;
import com.example.messagemod.infra.db.HibernateMessageRepository;
import com.example.messagemod.infra.rate.InMemoryRateLimiter;
import com.example.messagemod.infra.service.DefaultMessageService;
import com.example.messagemod.infra.time.Clock;
import com.example.messagemod.proto.MessageProto;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class MessageServiceTest {
    static class SpyRepo extends HibernateMessageRepository {
        final AtomicReference<String> last = new AtomicReference<>();
        @Override public java.util.concurrent.CompletableFuture<Void> saveAsync(UUID id, String text) {
            last.set(text);
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        }
    }
    static class FixedClock implements Clock { final Instant now; FixedClock(Instant n){now=n;} public Instant now(){return now;} }

    @Test
    void trims_truncates_saves() {
        var repo = new SpyRepo();
        var svc = new DefaultMessageService(new InMemoryRateLimiter(1000, 60000), repo, new FixedClock(Instant.now()));

        String longText = "  " + "A".repeat(300) + "  ";
        byte[] bytes = MessageProto.Message.newBuilder().setText(longText).build().toByteArray();

        var res = svc.handle(UUID.randomUUID(), bytes);
        assertThat(res.accepted()).isTrue();
        assertThat(repo.last.get()).isEqualTo("A".repeat(256));
    }

    @Test
    void empty_rejected() {
        var repo = new SpyRepo();
        var svc = new DefaultMessageService(new InMemoryRateLimiter(1000, 60000), repo, new FixedClock(Instant.now()));

        byte[] bytes = MessageProto.Message.newBuilder().setText("   ").build().toByteArray();
        var res = svc.handle(UUID.randomUUID(), bytes);

        assertThat(res.accepted()).isFalse();
        assertThat(res.reason()).isEqualTo(MessageService.Reason.EMPTY);
    }
}
