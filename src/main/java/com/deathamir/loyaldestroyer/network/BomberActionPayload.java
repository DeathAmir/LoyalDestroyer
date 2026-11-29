package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.BomberEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public record BomberActionPayload(int entityId) implements CustomPacketPayload {
    public static final Type<BomberActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "bomber_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BomberActionPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, BomberActionPayload::entityId, BomberActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(TYPE, STREAM_CODEC, BomberActionPayload::handle);
    }

    private static void handle(BomberActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                Entity vehicle = player.getVehicle();
                if (vehicle instanceof BomberEntity bomber && vehicle.getId() == payload.entityId()) {
                    bomber.dropBomb(player);
                }
            }
        });
    }
}
