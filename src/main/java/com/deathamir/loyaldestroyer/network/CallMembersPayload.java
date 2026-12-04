package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public record CallMembersPayload(List<Vec3> targets, int bombKind, int aircraftKind)
        implements CustomPacketPayload {
    public static final Type<CallMembersPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "call_members"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CallMembersPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeVarInt(value.targets().size());
                for (Vec3 target : value.targets()) {
                    buf.writeDouble(target.x);
                    buf.writeDouble(target.y);
                    buf.writeDouble(target.z);
                }
                buf.writeVarInt(value.bombKind());
                buf.writeVarInt(value.aircraftKind());
            },
            buf -> {
                int count = Math.max(0, Math.min(8, buf.readVarInt()));
                List<Vec3> targets = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    targets.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
                }
                return new CallMembersPayload(List.copyOf(targets), buf.readVarInt(), buf.readVarInt());
            });

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}