package com.example.messagemod;

import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.UUID;

public class DatabaseTestUtils {

    public static void createTables(PostgreSQLContainer<?> pg) {
        try (Connection conn = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             var stmt = conn.createStatement()) {

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS messages (
                    id   SERIAL PRIMARY KEY,
                    uuid UUID NOT NULL,
                    text VARCHAR(256) NOT NULL
                )
            """);

            stmt.execute("""
                CREATE INDEX IF NOT EXISTS idx_messages_uuid 
                ON messages(uuid)
            """);

        } catch (Exception e) {
            throw new RuntimeException("Failed to create test tables", e);
        }
    }

    public static String getMessageText(PostgreSQLContainer<?> pg, UUID playerId) {
        try (Connection conn = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             var ps = conn.prepareStatement("SELECT text FROM messages WHERE uuid = ? ORDER BY id DESC LIMIT 1")) {

            ps.setObject(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("text") : null;
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to read message text", e);
        }
    }

    public static int getMessageCount(PostgreSQLContainer<?> pg, UUID playerId) {
        try (Connection conn = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             var ps = conn.prepareStatement("SELECT COUNT(*) as count FROM messages WHERE uuid = ?")) {

            ps.setObject(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("count") : 0;
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to count messages", e);
        }
    }

    public static void clearMessages(PostgreSQLContainer<?> pg) {
        try (Connection conn = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             var stmt = conn.createStatement()) {

            stmt.execute("DELETE FROM messages");

        } catch (Exception e) {
            throw new RuntimeException("Failed to clear messages", e);
        }
    }
}
