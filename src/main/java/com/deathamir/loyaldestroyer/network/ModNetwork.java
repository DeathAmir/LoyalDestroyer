package com.deathamir.loyaldestroyer.network;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.event.TargetEvents;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.UUID;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private static final double MAX_MARK_DISTANCE = 180.0;
    private static final double CINEMATIC_APPROACH_DISTANCE = 18.0 * 16.0;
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
        registrar.playToServer(TargetStrikePayload.TYPE, TargetStrikePayload.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    var player = context.player();
                    if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
                    Entity entity = level.getEntity(payload.targetEntityId());
                    if (!(entity instanceof ArmorStand stand)
                            || !stand.getPersistentData().getBoolean(TargetEvents.MARKER_DATA)
                            || stand.distanceToSqr(player) > 64.0) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("TARGET: marker not found or too far away."), true);
                        return;
                    }
                    if (!TargetEvents.schedule(stand, level, (ServerPlayer) player, payload.bombKind(),
                            payload.aircraftKind(), payload.delaySeconds(), payload.bombCount())) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("TARGET: a strike is already scheduled."), true);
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
                        if (target.distanceTo(player.position()) > MAX_MARK_DISTANCE
                                || target.y < level.getMinBuildHeight() + 2
                                || target.y > level.getMaxBuildHeight() - 90
                                || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(target))) {
                            continue;
                        }
                        AircraftEntity bomber = ModEntities.aircraft(aircraftType).get().create(level);
                        if (bomber == null) continue;
                        Vec3 direction = new Vec3(target.x - player.getX(), 0.0, target.z - player.getZ()).normalize();
                        if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0.0, 0.0, 1.0);
                        double missionAltitude = bombType.hasParachute() ? 420.0 : 65.0;
                        double spawnY = target.y + missionAltitude;
                        Vec3 spawn = target.subtract(direction.scale(CINEMATIC_APPROACH_DISTANCE)).add(0.0, spawnY - target.y, 0.0);
                        bomber.setPos(spawn.x, spawn.y, spawn.z);
                        bomber.setYRot((float) (net.minecraft.util.Mth.atan2(-direction.x, direction.z) * 57.29577951308232));
                        bomber.setXRot(0.0F);
                        bomber.setCallTarget(target, bombType);
                        bomber.setCustomName(net.minecraft.network.chat.Component.literal("AIRSTRIKE // " + player.getGameProfile().getName()));
                        bomber.setCustomNameVisible(true);
                        bomber.setGlowingTag(true);
                        if (level.addFreshEntity(bomber)) {
                            dispatched++;
                            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                                    "STRIKE MARKED // " + player.getGameProfile().getName() + " // X "
                                            + net.minecraft.util.Mth.floor(target.x) + " Y "
                                            + net.minecraft.util.Mth.floor(target.y) + " Z "
                                            + net.minecraft.util.Mth.floor(target.z)), false);
                        } else {
                            bomber.releaseMissionChunkTickets(level);
                        }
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

    public static boolean dispatchTargetStrike(net.minecraft.server.level.ServerLevel level, Vec3 target,
                                                BombType bombType, AircraftType aircraftType, int bombCount,
                                                UUID markerId, String ownerName,
                                                net.minecraft.world.entity.player.Player owner) {
        Vec3 direction = owner == null
                ? new Vec3(0.0, 0.0, 1.0)
                : new Vec3(target.x - owner.getX(), 0.0, target.z - owner.getZ()).normalize();
        if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0.0, 0.0, 1.0);
        AircraftEntity bomber = ModEntities.aircraft(aircraftType).get().create(level);
        if (bomber == null) return false;
        double altitude = bombType.hasParachute() ? 420.0 : 65.0;
        Vec3 spawn = target.subtract(direction.scale(CINEMATIC_APPROACH_DISTANCE)).add(0.0, altitude, 0.0);
        bomber.setPos(spawn.x, spawn.y, spawn.z);
        bomber.setYRot((float) (net.minecraft.util.Mth.atan2(-direction.x, direction.z) * 57.29577951308232));
        bomber.setXRot(0.0F);
        bomber.setCallTarget(target, bombType, bombCount, markerId);
        bomber.setCustomName(net.minecraft.network.chat.Component.literal("AIRSTRIKE // " + ownerName));
        bomber.setCustomNameVisible(true);
        bomber.setGlowingTag(true);
        if (!level.addFreshEntity(bomber)) {
            bomber.releaseMissionChunkTickets(level);
            if (owner != null) owner.displayClientMessage(net.minecraft.network.chat.Component.literal("TARGET: bomber spawn failed; check loaded chunks."), true);
            return false;
        }
        if (owner != null) {
            owner.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "TARGET // AIRSTRIKE INBOUND // X " + net.minecraft.util.Mth.floor(target.x)
                            + " Y " + net.minecraft.util.Mth.floor(target.y)
                            + " Z " + net.minecraft.util.Mth.floor(target.z)
                            + " // BOMBS: " + bombCount), false);
        }
        return true;
    }

    private ModNetwork() {
    }
}
