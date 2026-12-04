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
                    if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
                    if (!player.getInventory().contains(new ItemStack(ModItems.CALL_OF_MEMBERS.get()))) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("CALL OF MEMBERS: item not found in your inventory."), true);
                        return;
                    }
                    if (player.getCooldowns().isOnCooldown(ModItems.CALL_OF_MEMBERS.get())) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("CALL OF MEMBERS: support is rearming."), true);
                        return;
                    }
                    if (payload.targets().isEmpty() || payload.targets().size() > 8) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("CALL OF MEMBERS: mark at least one target."), true);
                        return;
                    }
                    AircraftType aircraftType = AircraftType.byOrdinal(payload.aircraftKind());
                    BombType bombType = BombType.byOrdinal(payload.bombKind());
                    int dispatched = 0;
                    for (Vec3 target : payload.targets()) {
                        if (target.distanceTo(player.position()) > 160.0
                                || target.y < level.getMinBuildHeight() + 2
                                || target.y > level.getMaxBuildHeight() - 90
                                || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(target))) {
                            continue;
                        }
                        AircraftEntity bomber = ModEntities.aircraft(aircraftType).get().create(level);
                        if (bomber == null) continue;
                        Vec3 direction = new Vec3(target.x - player.getX(), 0.0, target.z - player.getZ()).normalize();
                        if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0.0, 0.0, 1.0);
                        double spawnY = Math.min(level.getMaxBuildHeight() - 12.0, Math.max(player.getY() + 65.0, target.y + 65.0));
                        spawnY = Math.max(level.getMinBuildHeight() + 8.0, spawnY);
                        Vec3 spawn = new Vec3(player.getX(), spawnY, player.getZ()).subtract(direction.scale(128.0));
                        bomber.setPos(spawn.x, spawn.y, spawn.z);
                        bomber.setCallTarget(target, bombType);
                        if (level.addFreshEntity(bomber)) dispatched++;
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
