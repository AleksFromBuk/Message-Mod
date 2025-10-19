package com.example.messagemod;

import com.example.messagemod.network.MessagePayload;
import com.example.messagemod.proto.MessageProto;
import com.example.messagemod.screen.MessageScreen;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

/**
 * Клиентский энтрипоинт. Регистрирует хоткей и C2S payload.
 */
public class MessageModClient implements ClientModInitializer {
    private static KeyMapping openScreenKey;

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.playC2S().register(MessagePayload.ID, MessagePayload.CODEC);

        openScreenKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.messagemod.open_screen",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.messagemod.general"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openScreenKey.consumeClick()) {
                if (client.player != null) {
                    client.setScreen(new MessageScreen());
                }
            }
        });

        MessageMod.LOGGER.info("Client initialized");
    }

    public static void sendMessageToServer(String text) {
        var msg = MessageProto.Message.newBuilder().setText(text).build();
        ClientPlayNetworking.send(new MessagePayload(msg.toByteArray()));

        var mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("message.messagemod.sent"), false);
        }
    }
}