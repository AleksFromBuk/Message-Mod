package com.example.messagemod;

import com.example.messagemod.domain.MessageService;
import com.example.messagemod.infra.db.DatabaseManager;
import com.example.messagemod.infra.db.HibernateMessageRepository;
import com.example.messagemod.infra.rate.InMemoryRateLimiter;
import com.example.messagemod.infra.service.DefaultMessageService;
import com.example.messagemod.infra.time.SystemClock;
import com.example.messagemod.proto.MessageProto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class MessageNetworkIntegrationTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test_db")
            .withUsername("test_user")
            .withPassword("test_pass");

    private MessageService messageService;

    @BeforeEach
    void setup() {
        System.setProperty("DB_URL", pg.getJdbcUrl());
        System.setProperty("DB_USERNAME", pg.getUsername());
        System.setProperty("DB_PASSWORD", pg.getPassword());

        DatabaseTestUtils.createTables(pg);
        DatabaseManager.init();

        messageService = new DefaultMessageService(
                new InMemoryRateLimiter(1000, 60000),
                new HibernateMessageRepository(),
                new SystemClock()
        );
    }

    @Test
    void shouldProcessValidMessageEndToEnd() throws Exception {
        UUID playerId = UUID.randomUUID();
        String testMessage = "Test network message";

        byte[] protobufBytes = MessageProto.Message.newBuilder()
                .setText(testMessage)
                .build()
                .toByteArray();

        MessageService.Result result = messageService.handle(playerId, protobufBytes);

        assertThat(result.accepted()).isTrue();
        assertThat(result.reason()).isEqualTo(MessageService.Reason.OK);

        Thread.sleep(500);

        String savedText = DatabaseTestUtils.getMessageText(pg, playerId);
        assertThat(savedText).isEqualTo(testMessage);
    }

    @Test
    void shouldRejectMessageWhenRateLimited() throws Exception {
        UUID playerId = UUID.randomUUID();
        String message1 = "First message";
        String message2 = "Second message";

        byte[] protobuf1 = MessageProto.Message.newBuilder().setText(message1).build().toByteArray();
        byte[] protobuf2 = MessageProto.Message.newBuilder().setText(message2).build().toByteArray();

        MessageService.Result result1 = messageService.handle(playerId, protobuf1);
        MessageService.Result result2 = messageService.handle(playerId, protobuf2);

        assertThat(result1.accepted()).isTrue();
        assertThat(result2.accepted()).isFalse();
        assertThat(result2.reason()).isEqualTo(MessageService.Reason.RATE_LIMITED);

        Thread.sleep(500);
        int messageCount = DatabaseTestUtils.getMessageCount(pg, playerId);
        assertThat(messageCount).isEqualTo(1);
    }
}