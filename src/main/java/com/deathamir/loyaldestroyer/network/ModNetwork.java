package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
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
        registrar.playToServer(CallMembersPayload.TYPE, CallMembersPayload.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    var player = context.player();
                    if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)
                            || !player.getInventory().contains(new ItemStack(ModItems.CALL_OF_MEMBERS.get()))
                            || player.getCooldowns().isOnCooldown(ModItems.CALL_OF_MEMBERS.get())) {
                        return;
                    }
                    Vec3 target = new Vec3(payload.x(), payload.y(), payload.z());
                    if (target.distanceTo(player.position()) > 4096.0
                            || target.y < level.getMinBuildHeight() + 2
                            || target.y > level.getMaxBuildHeight() - 8) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                "Airstrike coordinates are outside the allowed mission area."), true);
                        return;
                    }
                    AircraftType aircraftType = AircraftType.byOrdinal(payload.aircraftKind());
                    AircraftEntity bomber = ModEntities.aircraft(aircraftType).get().create(level);
                    if (bomber == null) {
                        return;
                    }
                    Vec3 approach = new Vec3(1.0, 0.0, 1.0).normalize();
                    Vec3 spawn = target.subtract(approach.scale(240.0)).add(0.0, 105.0, 0.0);
                    bomber.setPos(spawn.x, spawn.y, spawn.z);
                    bomber.setCallTarget(target, BombType.byOrdinal(payload.bombKind()));
                    level.addFreshEntity(bomber);
                    player.getCooldowns().addCooldown(ModItems.CALL_OF_MEMBERS.get(), 600);
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "CALL OF MEMBERS: bomber dispatched."), true);
                }));
    }

    private ModNetwork() {
    }
}
