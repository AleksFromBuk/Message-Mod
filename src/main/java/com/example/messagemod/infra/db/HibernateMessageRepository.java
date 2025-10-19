package com.example.messagemod.infra.db;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class HibernateMessageRepository {
    public CompletableFuture<Void> saveAsync(UUID playerId, String text) {
        return DatabaseManager.saveMessageAsync(playerId, text);
    }
}
