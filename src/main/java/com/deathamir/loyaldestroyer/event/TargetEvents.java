package com.deathamir.loyaldestroyer.event;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.item.TargetItem;
import com.deathamir.loyaldestroyer.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.TicketType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class TargetEvents {
    public static final String MARKER_DATA = "LoyalDestroyerTarget";
    private static final String SCHEDULED = "LoyalDestroyerStrikeScheduled";
    private static final String EXECUTE_AT = "LoyalDestroyerStrikeAt";
    private static final String BOMB_KIND = "LoyalDestroyerStrikeBomb";
    private static final String AIRCRAFT_KIND = "LoyalDestroyerStrikeAircraft";
    private static final String OWNER_UUID = "LoyalDestroyerStrikeOwnerUUID";
    private static final String OWNER_NAME = "LoyalDestroyerStrikeOwnerName";

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof ArmorStand stand) || !(entity.level() instanceof ServerLevel level)) return;
        var data = stand.getPersistentData();
        if (!data.getBoolean(MARKER_DATA) || !data.getBoolean(SCHEDULED)) return;
        long executeAt = data.getLong(EXECUTE_AT);
        if (level.getGameTime() < executeAt) {
            if (level.getGameTime() % 20L == 0L) {
                ServerPlayer owner = parseOwner(level, data.getString(OWNER_UUID));
                if (owner != null) {
                    long remaining = Math.max(0L, (executeAt - level.getGameTime() + 19L) / 20L);
                    owner.displayClientMessage(Component.literal("TARGET // STRIKE IN " + remaining + "s"), true);
                }
            }
            return;
        }
        data.putBoolean(SCHEDULED, false);
        BlockPos ticketKey = stand.blockPosition();
        level.getChunkSource().removeRegionTicket(TicketType.PORTAL, new ChunkPos(ticketKey), 3, ticketKey, true);
        BombType bomb = BombType.byOrdinal(data.getInt(BOMB_KIND));
        AircraftType aircraft = AircraftType.byOrdinal(data.getInt(AIRCRAFT_KIND));
        String ownerName = data.getString(OWNER_NAME);
        ServerPlayer owner = parseOwner(level, data.getString(OWNER_UUID));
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
        data.putString(OWNER_UUID, player.getUUID().toString());
        data.putString(OWNER_NAME, player.getGameProfile().getName());
        data.putLong(EXECUTE_AT, level.getGameTime() + delay * 20L);
        data.putBoolean(SCHEDULED, true);
        BlockPos ticketKey = stand.blockPosition();
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(ticketKey), 3, ticketKey, true);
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