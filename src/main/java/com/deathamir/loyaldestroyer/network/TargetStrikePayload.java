package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TargetStrikePayload(int targetEntityId, int bombKind, int aircraftKind, int delaySeconds,
                                  int bombCount) implements CustomPacketPayload {
    public static final Type<TargetStrikePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "target_strike"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TargetStrikePayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeVarInt(value.targetEntityId());
                buf.writeVarInt(value.bombKind());
                buf.writeVarInt(value.aircraftKind());
                buf.writeVarInt(value.delaySeconds());
                buf.writeVarInt(value.bombCount());
            },
            buf -> new TargetStrikePayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}