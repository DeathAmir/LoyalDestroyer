package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Pilot input: held throttle direction (-1/0/1) plus an optional one-shot action. */
public record AircraftInputPayload(int entityId, byte throttle, byte action) implements CustomPacketPayload {
    public static final byte NONE = 0;
    public static final byte DROP = 1;
    public static final byte CARPET = 2;
    public static final byte BAY = 3;
    public static final byte GEAR = 4;
    public static final byte DISMOUNT = 5;
    public static final byte RADAR = 6;

    public static final Type<AircraftInputPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "aircraft_input"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AircraftInputPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AircraftInputPayload::entityId,
            ByteBufCodecs.BYTE, AircraftInputPayload::throttle,
            ByteBufCodecs.BYTE, AircraftInputPayload::action,
            AircraftInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
