package com.example.messagemod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * C2S payload с «сырыми» protobuf-байтами.
 */
public record MessagePayload(byte[] bytes) implements CustomPacketPayload {

    public static final Type<MessagePayload> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath("messagemod", "message"));

    public static final StreamCodec<FriendlyByteBuf, MessagePayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeByteArray(payload.bytes),
                    buf -> new MessagePayload(buf.readByteArray())
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() { return ID; }
}