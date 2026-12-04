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
                            || player.getCooldowns().isOnCooldown(ModItems.CALL_OF_MEMBERS.get())
                            || payload.targets().isEmpty() || payload.targets().size() > 8) {
                        return;
                    }
                    AircraftType aircraftType = AircraftType.byOrdinal(payload.aircraftKind());
                    BombType bombType = BombType.byOrdinal(payload.bombKind());
                    int dispatched = 0;
                    for (Vec3 target : payload.targets()) {
                        if (target.distanceTo(player.position()) > 4096.0
                                || target.y < level.getMinBuildHeight() + 2
                                || target.y > level.getMaxBuildHeight() - 8
                                || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(target))) {
                            continue;
                        }
                        AircraftEntity bomber = ModEntities.aircraft(aircraftType).get().create(level);
                        if (bomber == null) continue;
                        Vec3 approach = new Vec3(1.0, 0.0, 1.0).normalize();
                        Vec3 spawn = target.subtract(approach.scale(420.0)).add(0.0, 170.0, 0.0);
                        bomber.setPos(spawn.x, spawn.y, spawn.z);
                        bomber.setCallTarget(target, bombType);
                        level.addFreshEntity(bomber);
                        dispatched++;
                    }
                    if (dispatched > 0) {
                        player.getCooldowns().addCooldown(ModItems.CALL_OF_MEMBERS.get(), 600);
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                "CALL OF MEMBERS: " + dispatched + " bomber(s) dispatched."), true);
                    } else {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                "No valid marked targets are loaded in this dimension."), true);
                    }
                }));
    }

    private ModNetwork() {
    }
}
