package com.example.messagemod;

import com.example.messagemod.domain.MessageService;
import com.example.messagemod.infra.db.DatabaseManager;
import com.example.messagemod.infra.db.HibernateMessageRepository;
import com.example.messagemod.infra.rate.InMemoryRateLimiter;
import com.example.messagemod.infra.service.DefaultMessageService;
import com.example.messagemod.infra.time.Clock;
import com.example.messagemod.proto.MessageProto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class FullMessageFlowIntegrationTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test_db")
            .withUsername("test_user")
            .withPassword("test_pass");

    private MessageService messageService;
    private HibernateMessageRepository repository;
    private TestClock testClock;

    @BeforeEach
    void setup() {
        System.setProperty("DB_URL", pg.getJdbcUrl());
        System.setProperty("DB_USERNAME", pg.getUsername());
        System.setProperty("DB_PASSWORD", pg.getPassword());

        DatabaseTestUtils.createTables(pg);
        DatabaseManager.init();

        repository = new HibernateMessageRepository();
        testClock = new TestClock(Instant.now());
        var rateLimiter = new InMemoryRateLimiter(1000, 60000);

        messageService = new DefaultMessageService(rateLimiter, repository, testClock);
    }

    @Test
    void shouldHandleCompleteMessageFlow() throws Exception {
        UUID playerId = UUID.randomUUID();
        String originalText = "  This message should be trimmed and truncated if needed  ";
        String expectedText = "This message should be trimmed and truncated if needed";

        byte[] protobufData = MessageProto.Message.newBuilder()
                .setText(originalText)
                .build()
                .toByteArray();

        var result = messageService.handle(playerId, protobufData);

        assertThat(result.accepted()).isTrue();
        assertThat(result.reason()).isEqualTo(MessageService.Reason.OK);

        CountDownLatch latch = new CountDownLatch(1);
        new Thread(() -> {
            try {
                Thread.sleep(500);
                latch.countDown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();

        latch.await(2, TimeUnit.SECONDS);

        String savedText = DatabaseTestUtils.getMessageText(pg, playerId);
        assertThat(savedText).isEqualTo(expectedText);
    }

    @Test
    void shouldHandleVeryLongMessage() throws Exception {
        UUID playerId = UUID.randomUUID();
        String veryLongText = "A".repeat(300); // 300 символов
        String expectedText = "A".repeat(256); // Должно обрезаться до 256

        byte[] protobufData = MessageProto.Message.newBuilder()
                .setText(veryLongText)
                .build()
                .toByteArray();

        var result = messageService.handle(playerId, protobufData);

        assertThat(result.accepted()).isTrue();

        Thread.sleep(500);

        String savedText = DatabaseTestUtils.getMessageText(pg, playerId);
        assertThat(savedText).hasSize(256);
        assertThat(savedText).isEqualTo(expectedText);
    }

    @Test
    void shouldRejectInvalidProtobuf() {
        UUID playerId = UUID.randomUUID();
        byte[] invalidProtobuf = "definitely not valid protobuf".getBytes(); // Невалидные байты

        var result = messageService.handle(playerId, invalidProtobuf);

        assertThat(result.accepted()).isFalse();
        assertThat(result.reason()).isEqualTo(MessageService.Reason.INVALID_PROTOBUF);
    }

    static class TestClock implements Clock {
        private final Instant currentTime;

        TestClock(Instant startTime) {
            this.currentTime = startTime;
        }

        @Override
        public Instant now() {
            return currentTime;
        }
    }
}
