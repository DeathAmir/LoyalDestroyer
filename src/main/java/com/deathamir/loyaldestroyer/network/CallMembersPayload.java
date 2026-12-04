package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CallMembersPayload(double x, double y, double z, int bombKind, int aircraftKind)
        implements CustomPacketPayload {
    public static final Type<CallMembersPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "call_members"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CallMembersPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, CallMembersPayload::x,
            ByteBufCodecs.DOUBLE, CallMembersPayload::y,
            ByteBufCodecs.DOUBLE, CallMembersPayload::z,
            ByteBufCodecs.VAR_INT, CallMembersPayload::bombKind,
            ByteBufCodecs.VAR_INT, CallMembersPayload::aircraftKind,
            CallMembersPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
