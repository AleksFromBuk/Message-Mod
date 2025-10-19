package com.example.messagemod;

import com.example.messagemod.infra.db.DatabaseManager;
import com.example.messagemod.infra.db.HibernateMessageRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class HibernateRepositoryIT {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("minecraft_db")
            .withUsername("minecraft_user")
            .withPassword("minecraft_password");

    @BeforeAll
    static void setup() {
        System.setProperty("DB_URL", pg.getJdbcUrl());
        System.setProperty("DB_USERNAME", pg.getUsername());
        System.setProperty("DB_PASSWORD", pg.getPassword());

        try (var conn = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             var stmt = conn.createStatement()) {
            stmt.execute("""
                        CREATE TABLE IF NOT EXISTS messages (
                            id   SERIAL PRIMARY KEY,
                            uuid UUID NOT NULL,
                            text VARCHAR(256) NOT NULL
                        )
                    """);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        DatabaseManager.init();
    }

    @AfterAll
    static void tearDown() {
        DatabaseManager.close();
    }

    @Test
    void saves_row() throws Exception {
        var repo = new HibernateMessageRepository();
        UUID id = UUID.randomUUID();

        repo.saveAsync(id, "hello db").get(3, java.util.concurrent.TimeUnit.SECONDS);

        try (var c = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             var ps = c.prepareStatement("SELECT text FROM messages WHERE uuid = ?")) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("text")).isEqualTo("hello db");
            }
        }
    }
}

