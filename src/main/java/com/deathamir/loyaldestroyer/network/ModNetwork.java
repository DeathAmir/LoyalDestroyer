package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(AircraftInputPayload.TYPE, AircraftInputPayload.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    Entity e = context.player().level().getEntity(payload.entityId());
                    if (e instanceof AircraftEntity aircraft && aircraft.getControllingPilot() == context.player()) {
                        aircraft.handleInput(payload.throttle(), payload.action());
                    }
                }));
    }

    private ModNetwork() {
    }
}
