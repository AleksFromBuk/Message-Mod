package com.example.messagemod.network;

import com.example.messagemod.MessageMod;
import com.example.messagemod.domain.MessageService;
import com.example.messagemod.domain.RateLimiter;
import com.example.messagemod.infra.db.HibernateMessageRepository;
import com.example.messagemod.infra.rate.InMemoryRateLimiter;
import com.example.messagemod.infra.service.DefaultMessageService;
import com.example.messagemod.infra.time.SystemClock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Серверная обработка C2S payload'а. Mojmap + Fabric API.
 */
public final class PacketHandler {
    private static final RateLimiter RL = new InMemoryRateLimiter(1000, 5 * 60_000);
    private static final MessageService SERVICE =
            new DefaultMessageService(RL, new HibernateMessageRepository(), new SystemClock());

    private PacketHandler() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(
                MessagePayload.ID,
                (payload, ctx) -> {
                    ServerPlayer player = ctx.player();
                    if (player == null) return;
                    UUID id = player.getUUID();
                    byte[] bytes = payload.bytes();

                    ctx.server().execute(() -> {
                        var res = SERVICE.handle(id, bytes);
                        if (!res.accepted()) {
                            ServerPlayer sp = ctx.server().getPlayerList().getPlayer(id);
                            if (sp != null) {
                                switch (res.reason()) {
                                    case INVALID_PROTOBUF, EMPTY ->
                                            sp.sendSystemMessage(Component.translatable("message.messagemod.error.invalid_format"));
                                    case RATE_LIMITED ->
                                            sp.sendSystemMessage(Component.translatable("message.messagemod.error.rate_limited"));
                                    default -> {
                                    }
                                }
                            }
                            MessageMod.LOGGER.warn("Rejected {}: {}", id, res.reason());
                        }
                    });
                }
        );
    }

    public static void sweep() {
        RL.sweep(new SystemClock().now());
    }
}