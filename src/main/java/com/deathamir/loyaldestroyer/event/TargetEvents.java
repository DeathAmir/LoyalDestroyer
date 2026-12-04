package com.deathamir.loyaldestroyer.event;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.client.TargetStrikeScreen;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.item.TargetItem;
import com.deathamir.loyaldestroyer.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class TargetEvents {
    public static final String MARKER_DATA = "LoyalDestroyerTarget";
    private static final String SCHEDULED = "LoyalDestroyerStrikeScheduled";
    private static final String EXECUTE_AT = "LoyalDestroyerStrikeAt";
    private static final String BOMB_KIND = "LoyalDestroyerStrikeBomb";
    private static final String AIRCRAFT_KIND = "LoyalDestroyerStrikeAircraft";
    private static final String OWNER = "LoyalDestroyerStrikeOwner";

    @SubscribeEvent
    public static void onTargetInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof ArmorStand stand)
                || stand.getCustomName() == null
                || !TargetItem.MARKER_NAME.equals(stand.getCustomName().getString())
                || !event.getEntity().isShiftKeyDown()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide && FMLEnvironment.dist == Dist.CLIENT) {
            Minecraft.getInstance().setScreen(new TargetStrikeScreen(stand.getId(), stand.blockPosition()));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof ArmorStand stand) || !(entity.level() instanceof ServerLevel level)) return;
        var data = stand.getPersistentData();
        if (!data.getBoolean(MARKER_DATA) || !data.getBoolean(SCHEDULED)) return;
        long executeAt = data.getLong(EXECUTE_AT);
        if (level.getGameTime() < executeAt) {
            if (level.getGameTime() % 20L == 0L) {
                ServerPlayer owner = parseOwner(level, data.getString(OWNER));
                if (owner != null) {
                    long remaining = Math.max(0L, (executeAt - level.getGameTime() + 19L) / 20L);
                    owner.displayClientMessage(Component.literal("TARGET // STRIKE IN " + remaining + "s"), true);
                }
            }
            return;
        }
        data.putBoolean(SCHEDULED, false);
        BombType bomb = BombType.byOrdinal(data.getInt(BOMB_KIND));
        AircraftType aircraft = AircraftType.byOrdinal(data.getInt(AIRCRAFT_KIND));
        String ownerName = data.getString(OWNER);
        ServerPlayer owner = parseOwner(level, ownerName);
        Vec3 target = stand.position();
        ModNetwork.dispatchTargetStrike(level, target, bomb, aircraft, ownerName, owner);
        data.remove(EXECUTE_AT);
    }

    public static boolean schedule(ArmorStand stand, ServerLevel level, ServerPlayer player,
                                   int bombKind, int aircraftKind, int delaySeconds) {
        var data = stand.getPersistentData();
        if (!data.getBoolean(MARKER_DATA) || data.getBoolean(SCHEDULED)) return false;
        int delay = Math.max(5, Math.min(120, delaySeconds));
        data.putInt(BOMB_KIND, BombType.byOrdinal(bombKind).ordinal());
        data.putInt(AIRCRAFT_KIND, AircraftType.byOrdinal(aircraftKind).ordinal());
        data.putString(OWNER, player.getUUID().toString());
        data.putLong(EXECUTE_AT, level.getGameTime() + delay * 20L);
        data.putBoolean(SCHEDULED, true);
        player.displayClientMessage(Component.literal("TARGET // COUNTDOWN STARTED: " + delay + "s"), true);
        return true;
    }

    private static ServerPlayer parseOwner(ServerLevel level, String value) {
        try {
            return level.getServer().getPlayerList().getPlayer(UUID.fromString(value));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private TargetEvents() {
    }
}