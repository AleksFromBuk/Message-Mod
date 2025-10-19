package com.example.messagemod;

import com.example.messagemod.db.DatabaseManager;
import com.example.messagemod.network.MessagePayload;
import com.example.messagemod.network.PacketHandler;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Серверный энтрипоинт (Mojmap совместим).
 */
public class MessageMod implements ModInitializer {
    public static final String MOD_ID = "messagemod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Message Mod");

        PayloadTypeRegistry.playC2S().register(MessagePayload.ID, MessagePayload.CODEC);

        PacketHandler.registerServerReceivers();

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            try {
                DatabaseManager.init();

            } catch (Exception e) {
                LOGGER.error("DB init error", e);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            DatabaseManager.close();
            LOGGER.info("DB closed");
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> PacketHandler.sweep());
    }
}