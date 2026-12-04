package com.deathamir.loyaldestroyer.entity;

import com.deathamir.loyaldestroyer.blast.Sounds;
import com.deathamir.loyaldestroyer.core.AircraftSpec;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BayLayout;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.item.BombItem;
import com.deathamir.loyaldestroyer.network.AircraftInputPayload;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * A rideable bomber. The server is authoritative: the pilot's look direction steers, W/S set the throttle and
 * G / H / B / R drop bombs, toggle carpet bombing, the bomb-bay doors and the landing gear.
 */
public class AircraftEntity extends Entity {
    private static final EntityDataAccessor<Float> THROTTLE =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BAY_OPEN =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GEAR_DOWN =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CARPET =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> BOMB_KIND =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOMB_COUNT =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RADAR_LOCKED =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RADAR_TARGET_FOUND =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RADAR_X =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADAR_Y =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADAR_Z =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CALL_MISSION =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> MISSION_X =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MISSION_Y =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MISSION_Z =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EXIT_X =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EXIT_Y =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EXIT_Z =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MISSION_DROPPED =
            SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DROP_X = SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DROP_Y = SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DROP_Z = SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.FLOAT);

    private final AircraftType type;

    // client-side animation state (0..1 fractions / degrees)
    public float roll;
    public float rollO;
    public float gearAnim;
    public float gearAnimO;
    public float doorAnim;
    public float doorAnimO;
    public float propAngle;
    public float propAngleO;
    public float wheelAngle;
    public float wheelAngleO;

    // server-side state
    private byte throttleInput;
    private int inputAge;
    private boolean pendingDrop;
    private int carpetTimer;
    private int missionDropCooldown;
    private ChunkPos missionTicketChunk;
    private BlockPos missionTicketKey;
    private ChunkPos nextMissionTicketChunk;
    private BlockPos nextMissionTicketKey;
    private int closeTimer;
    private float serverDoor;
    private Vec3 lastMove = Vec3.ZERO;
    private UUID targetMarkerId;

    public AircraftEntity(EntityType<?> entityType, Level level, AircraftType type) {
        super(entityType, level);
        this.type = type;
        this.blocksBuilding = true;
    }

    public AircraftType aircraftType() {
        return type;
    }

    public AircraftSpec spec() {
        return type.spec();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(THROTTLE, 0.0F);
        builder.define(SPEED, 0.0F);
        builder.define(ROLL, 0.0F);
        builder.define(BAY_OPEN, false);
        builder.define(GEAR_DOWN, true);
        builder.define(CARPET, false);
        builder.define(BOMB_KIND, 0);
        builder.define(BOMB_COUNT, 0);
        builder.define(RADAR_LOCKED, false);
        builder.define(RADAR_TARGET_FOUND, false);
        builder.define(RADAR_X, 0.0F);
        builder.define(RADAR_Y, 0.0F);
        builder.define(RADAR_Z, 0.0F);
        builder.define(CALL_MISSION, false);
        builder.define(MISSION_X, 0.0F);
        builder.define(MISSION_Y, 0.0F);
        builder.define(MISSION_Z, 0.0F);
        builder.define(EXIT_X, 0.0F);
        builder.define(EXIT_Y, 0.0F);
        builder.define(EXIT_Z, 0.0F);
        builder.define(MISSION_DROPPED, false);
        builder.define(DROP_X, 0.0F);
        builder.define(DROP_Y, 0.0F);
        builder.define(DROP_Z, 0.0F);
    }

    public float getThrottle() { return entityData.get(THROTTLE); }
    public float getSpeed() { return entityData.get(SPEED); }
    public boolean isBayOpen() { return entityData.get(BAY_OPEN); }
    public boolean isGearDown() { return entityData.get(GEAR_DOWN); }
    public boolean isCarpet() { return entityData.get(CARPET); }
    public BombType getBombKind() { return BombType.byOrdinal(entityData.get(BOMB_KIND)); }
    public int getBombCount() { return entityData.get(BOMB_COUNT); }

    public void setCallTarget(Vec3 target, BombType kind) {
        setCallTarget(target, kind, Math.min(12, BayLayout.capacity(type, kind)), null);
    }

    public void setCallTarget(Vec3 target, BombType kind, int bombCount, UUID markerId) {
        Vec3 direction = new Vec3(target.x - getX(), 0.0, target.z - getZ()).normalize();
        if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0.0, 0.0, 1.0);
        double missionAltitude = kind.hasParachute() ? 420.0 : 58.0;
        Vec3 drop = target.add(0.0, missionAltitude, 0.0);
        Vec3 exit = target.add(direction.scale(360.0)).add(0.0, missionAltitude + 110.0, 0.0);
        entityData.set(DROP_X, (float) drop.x);
        entityData.set(DROP_Y, (float) drop.y);
        entityData.set(DROP_Z, (float) drop.z);
        entityData.set(MISSION_X, (float) target.x);
        entityData.set(MISSION_Y, (float) target.y);
        entityData.set(MISSION_Z, (float) target.z);
        entityData.set(EXIT_X, (float) exit.x);
        entityData.set(EXIT_Y, (float) exit.y);
        entityData.set(EXIT_Z, (float) exit.z);
        entityData.set(BOMB_KIND, kind.ordinal());
        entityData.set(BOMB_COUNT, Math.max(1, Math.min(Math.min(12, BayLayout.capacity(type, kind)), bombCount)));
        targetMarkerId = markerId;
        entityData.set(BAY_OPEN, true);
        entityData.set(GEAR_DOWN, false);
        entityData.set(CALL_MISSION, true);
        entityData.set(MISSION_DROPPED, false);
        entityData.set(THROTTLE, 1.0F);
        if (level() instanceof ServerLevel server) {
            missionTicketChunk = new ChunkPos(blockPosition());
            missionTicketKey = missionTicketKey(server, missionTicketChunk);
            server.getChunkSource().addRegionTicket(TicketType.PORTAL, missionTicketChunk, 3, missionTicketKey, true);
        }
    }

    private static BlockPos missionTicketKey(ServerLevel level, ChunkPos chunk) {
        return new BlockPos(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ());
    }

    private void updateMissionChunkTickets(ServerLevel level, Vec3 direction) {
        if (missionTicketChunk == null) {
            missionTicketChunk = new ChunkPos(blockPosition());
            missionTicketKey = missionTicketKey(level, missionTicketChunk);
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, missionTicketChunk, 3, missionTicketKey, true);
        }
        if (tickCount % 100 == 0) {
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, missionTicketChunk, 3, missionTicketKey, true);
        }
        BlockPos ahead = BlockPos.containing(position().add(direction.scale(64.0)));
        ChunkPos desired = new ChunkPos(ahead);
        if (!desired.equals(missionTicketChunk) && !desired.equals(nextMissionTicketChunk)) {
            nextMissionTicketChunk = desired;
            nextMissionTicketKey = missionTicketKey(level, desired);
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, nextMissionTicketChunk, 3, nextMissionTicketKey, true);
        }
        if (nextMissionTicketChunk != null && level.getChunkSource().hasChunk(nextMissionTicketChunk.x, nextMissionTicketChunk.z)) {
            level.getChunkSource().removeRegionTicket(TicketType.PORTAL, missionTicketChunk, 3, missionTicketKey, true);
            missionTicketChunk = nextMissionTicketChunk;
            missionTicketKey = nextMissionTicketKey;
            nextMissionTicketChunk = null;
            nextMissionTicketKey = null;
        }
    }

    public void releaseMissionChunkTickets(ServerLevel level) {
        if (missionTicketChunk != null) {
            level.getChunkSource().removeRegionTicket(TicketType.PORTAL, missionTicketChunk, 3, missionTicketKey, true);
            missionTicketChunk = null;
            missionTicketKey = null;
        }
        if (nextMissionTicketChunk != null) {
            level.getChunkSource().removeRegionTicket(TicketType.PORTAL, nextMissionTicketChunk, 3, nextMissionTicketKey, true);
            nextMissionTicketChunk = null;
            nextMissionTicketKey = null;
        }
    }

    public boolean isRadarLocked() { return entityData.get(RADAR_LOCKED); }
    public boolean hasRadarTarget() { return entityData.get(RADAR_TARGET_FOUND); }
    public Vec3 getRadarTarget() {
        return new Vec3(entityData.get(RADAR_X), entityData.get(RADAR_Y), entityData.get(RADAR_Z));
    }

    /** The first passenger flies the aircraft. */
    public Player getControllingPilot() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    // ------------------------------------------------------------------ interaction
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 1024.0 * 1024.0;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof BombItem bomb) {
            if (!level().isClientSide) {
                load(player, held, bomb.type());
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive() && held.isEmpty()) {
            if (!level().isClientSide) {
                unload(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide && getPassengers().size() < 2) {
            player.startRiding(this);
            player.displayClientMessage(Component.translatable("message.loyaldestroyer.boarded"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void load(Player player, ItemStack held, BombType kind) {
        int capacity = BayLayout.capacity(type, kind);
        if (capacity <= 0) {
            player.displayClientMessage(Component.translatable("message.loyaldestroyer.too_big"), true);
            return;
        }
        if (getBombCount() > 0 && getBombKind() != kind) {
            player.displayClientMessage(Component.translatable("message.loyaldestroyer.mixed"), true);
            return;
        }
        int space = capacity - (getBombKind() == kind ? getBombCount() : 0);
        int amount = Math.min(space, held.getCount());
        if (amount <= 0) {
            player.displayClientMessage(Component.translatable("message.loyaldestroyer.full", capacity), true);
            return;
        }
        entityData.set(BOMB_KIND, kind.ordinal());
        entityData.set(BOMB_COUNT, getBombCount() + amount);
        if (!player.getAbilities().instabuild) {
            held.shrink(amount);
        }
        Sounds.play(level(), getX(), getY() + 2, getZ(), "block.piston.contract", 1.0F, 0.7F);
        player.displayClientMessage(Component.translatable("message.loyaldestroyer.loaded",
                getBombCount(), capacity, Component.translatable(kind.translationKey())), true);
    }

    private void unload(Player player) {
        int n = getBombCount();
        if (n <= 0) {
            return;
        }
        Item item = ModItems.itemFor(getBombKind());
        int remaining = n;
        while (remaining > 0) {
            int stack = Math.min(remaining, 16);
            player.getInventory().placeItemBackInInventory(new ItemStack(item, stack));
            remaining -= stack;
        }
        entityData.set(BOMB_COUNT, 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved() || level().isClientSide) {
            return false;
        }
        if (source.getEntity() instanceof Player player && !hasPassenger(player)) {
            if (!player.getAbilities().instabuild) {
                spawnAtLocation(new ItemStack(type == AircraftType.B29 ? ModItems.B29.get() : ModItems.B52H.get()));
            }
            if (getBombCount() > 0) {
                spawnAtLocation(new ItemStack(ModItems.itemFor(getBombKind()), getBombCount()));
            }
            if (level() instanceof ServerLevel server) releaseMissionChunkTickets(server);
            discard();
            return true;
        }
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    // ------------------------------------------------------------------ pilot input (server)
    public void handleInput(byte throttle, byte action) {
        this.throttleInput = (byte) Mth.clamp(throttle, -1, 1);
        this.inputAge = 0;
        switch (action) {
            case AircraftInputPayload.DROP -> requestDrop();
            case AircraftInputPayload.CARPET -> {
                boolean on = !isCarpet();
                entityData.set(CARPET, on && getBombCount() > 0);
                if (on) {
                    entityData.set(BAY_OPEN, true);
                    carpetTimer = 10;
                }
            }
            case AircraftInputPayload.BAY -> entityData.set(BAY_OPEN, !isBayOpen());
            case AircraftInputPayload.GEAR -> {
                if (!onGround()) {
                    entityData.set(GEAR_DOWN, !isGearDown());
                }
            }
            case AircraftInputPayload.DISMOUNT -> {
                Player p = getControllingPilot();
                if (p != null && onGround()) {
                    p.stopRiding();
                } else if (p != null) {
                    p.displayClientMessage(Component.translatable("message.loyaldestroyer.no_bailout"), true);
                }
            }
            case AircraftInputPayload.RADAR -> {
                entityData.set(RADAR_LOCKED, !isRadarLocked());
                if (isRadarLocked()) {
                    updateRadarLock();
                } else {
                    entityData.set(RADAR_TARGET_FOUND, false);
                }
            }
            default -> {
            }
        }
    }

    private void requestDrop() {
        if (getBombCount() <= 0) {
            Player p = getControllingPilot();
            if (p != null) {
                p.displayClientMessage(Component.translatable("message.loyaldestroyer.empty"), true);
            }
            return;
        }
        if (!isBayOpen()) {
            entityData.set(BAY_OPEN, true);
        }
        pendingDrop = true;
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
        } else {
            serverTick();
        }
    }

    private void clientTick() {
        rollO = roll;
        roll += (entityData.get(ROLL) - roll) * 0.5F;
        gearAnimO = gearAnim;
        gearAnim = Mth.clamp(gearAnim + (isGearDown() ? -1.0F : 1.0F) / 30.0F, 0.0F, 1.0F);
        doorAnimO = doorAnim;
        doorAnim = Mth.clamp(doorAnim + (isBayOpen() ? 1.0F : -1.0F) / 12.0F, 0.0F, 1.0F);
        propAngleO = propAngle;
        float spin = getThrottle() > 0.02F ? 40.0F + 120.0F * getThrottle() : (getPassengers().isEmpty() ? 0.0F : 14.0F);
        propAngle = (propAngle + spin) % 360.0F;
        wheelAngleO = wheelAngle;
        wheelAngle = (wheelAngle + (onGround() ? getSpeed() * 82.0F : getSpeed() * 20.0F)) % 360.0F;
    }

    private void serverTick() {
        AircraftSpec.Flight f = spec().flight;
        Player pilot = getControllingPilot();
        if (pilot != null && isRadarLocked()) {
            updateRadarLock();
        }
        if (++inputAge > 10) {
            throttleInput = 0;
        }
        float throttle = getThrottle();
        if (pilot != null) {
            throttle = Mth.clamp(throttle + throttleInput * 0.015F, 0.0F, 1.0F);
        } else if (entityData.get(CALL_MISSION)) {
            throttle = 1.0F;
        } else {
            throttle = Math.max(0.0F, throttle - 0.02F);
        }
        entityData.set(THROTTLE, throttle);

        double speed = getSpeed();
        double target = f.maxSpeed() * throttle;
        speed += Mth.clamp(target - speed, -f.accel() * 1.4, f.accel());
        speed = Math.min(speed, 1.85);
        if (speed < 0.003) {
            speed = 0.0;
        }

        boolean grounded = onGround();
        boolean callMission = pilot == null && entityData.get(CALL_MISSION);
        Vec3 missionAim = callMission
                ? (entityData.get(MISSION_DROPPED)
                    ? new Vec3(entityData.get(EXIT_X), entityData.get(EXIT_Y), entityData.get(EXIT_Z))
                    : new Vec3(entityData.get(DROP_X), entityData.get(DROP_Y), entityData.get(DROP_Z)))
                : Vec3.ZERO;
        Vec3 missionDelta = callMission ? missionAim.subtract(position()) : Vec3.ZERO;
        float missionYaw = callMission
                ? (float) (Mth.atan2(-missionDelta.x, missionDelta.z) * 57.29577951308232) : getYRot();
        float missionPitch = callMission
                ? (float) (-Mth.atan2(missionDelta.y, Math.max(1.0E-3, missionDelta.horizontalDistance()))
                    * 57.29577951308232) : 0.0F;
        if (callMission && !entityData.get(MISSION_DROPPED) && !pendingDrop) {
            double releaseRadius = getBombKind().hasParachute() ? 12.0 : 20.0;
            if (missionDelta.horizontalDistance() <= releaseRadius && Math.abs(missionDelta.y) <= 120.0) {
                pendingDrop = true;
            }
        }
        float targetYaw = pilot != null ? pilot.getYRot() : callMission ? (pendingDrop ? getYRot() : missionYaw) : getYRot();
        float targetPitch = pilot != null ? Mth.clamp(pilot.getXRot(), -35.0F, 35.0F)
                : callMission ? (pendingDrop ? getXRot() : Mth.clamp(missionPitch, -28.0F, 22.0F)) : 0.0F;
        float speedFrac = (float) Mth.clamp(speed / f.takeoffSpeed(), 0.0, 1.6);
        float yawRate = grounded ? 1.4F * Math.min(1.0F, speedFrac) : 1.6F + 1.2F * speedFrac;
        float yawError = Mth.wrapDegrees(targetYaw - getYRot());
        if (Math.abs(yawError) < 0.08F) {
            yawError = 0.0F;
        }
        float dyaw = Mth.clamp(yawError * 0.18F, -yawRate, yawRate);
        setYRot(getYRot() + dyaw);

        boolean canRotate = speed >= f.takeoffSpeed();
        float wantPitch = targetPitch;
        if (callMission && !entityData.get(MISSION_DROPPED)) {
            int highestTerrain = level().getMinBuildHeight();
            double headingX = Math.sin(Math.toRadians(getYRot()));
            double headingZ = -Math.cos(Math.toRadians(getYRot()));
            for (int distance : new int[]{24, 48, 72, 96}) {
                int aheadX = Mth.floor(getX() + headingX * distance);
                int aheadZ = Mth.floor(getZ() + headingZ * distance);
                if (level().hasChunkAt(new net.minecraft.core.BlockPos(aheadX, level().getMinBuildHeight(), aheadZ))) {
                    highestTerrain = Math.max(highestTerrain, level().getHeight(
                            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, aheadX, aheadZ));
                }
            }
            if (highestTerrain + 48.0 > getY()) wantPitch = -28.0F;
        }
        if (grounded && !(canRotate && targetPitch < -6.0F)) {
            wantPitch = 0.0F;
        }
        if (!grounded && speed < f.stallSpeed()) {
            wantPitch = Math.max(wantPitch, (float) (28.0 * (1.0 - speed / f.stallSpeed())));
        }
        float pitchError = wantPitch - getXRot();
        if (Math.abs(pitchError) < 0.06F) {
            pitchError = 0.0F;
        }
        float dpitch = Mth.clamp(pitchError * 0.14F, -0.85F, 0.85F);
        setXRot(getXRot() + dpitch);

        float rollTarget = grounded ? 0.0F : Mth.clamp(dyaw * 10.0F, -35.0F, 35.0F);
        float curRoll = entityData.get(ROLL);
        entityData.set(ROLL, curRoll + (rollTarget - curRoll) * 0.075F);

        if (callMission && entityData.get(MISSION_DROPPED) && missionDelta.horizontalDistance() < 34.0) {
            entityData.set(CALL_MISSION, false);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                        getX(), getY(), getZ(), 28, 3.0, 2.0, 3.0, 0.08);
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        getX(), getY() + 1.0, getZ(), 12, 1.4, 1.2, 1.4, 0.025);
                releaseMissionChunkTickets(server);
            }
            discard();
            return;
        }
        Vec3 dir = Vec3.directionFromRotation(getXRot(), getYRot());
        double vy = dir.y * speed;
        if (grounded && !(canRotate && getXRot() < -3.0F)) {
            vy = -0.08;
        } else if (speed < f.stallSpeed()) {
            vy -= (f.stallSpeed() - speed) / f.stallSpeed() * 0.5;
        } else if (throttle < 0.05F) {
            vy -= 0.02;
        }
        if (callMission && level() instanceof ServerLevel server) updateMissionChunkTickets(server, dir);
        Vec3 move = new Vec3(dir.x * speed, vy, dir.z * speed);
        move(MoverType.SELF, move);

        if (horizontalCollision) {
            if (callMission) {
                speed *= 0.88;
                setXRot(-28.0F);
                entityData.set(THROTTLE, 1.0F);
            } else if (grounded || speed < 0.5) {
                speed *= 0.4;
            } else {
                crash();
                return;
            }
        }
        if (verticalCollision && move.y < -0.55) {
            crash();
            return;
        }
        entityData.set(SPEED, (float) speed);
        lastMove = new Vec3(dir.x * speed, Math.max(vy, -1.0), dir.z * speed);
        if (callMission && level() instanceof net.minecraft.server.level.ServerLevel server && tickCount % 5 == 0) {
            Vec3 trail = position().subtract(dir.scale(18.0));
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    trail.x, trail.y + 1.0, trail.z, 2, 0.7, 0.45, 0.7, 0.006);
            if (tickCount % 15 == 0) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        trail.x, trail.y + 1.5, trail.z, 1, 0.45, 0.3, 0.45, 0.004);
            }
        }
        if (onGround() && !isGearDown()) {
            entityData.set(GEAR_DOWN, true);
        }
        bayTick();
        positionPassengersNow();
    }

    private void positionPassengersNow() {
        for (Entity p : getPassengers()) {
            positionRider(p, Entity::setPos);
        }
    }

    private void crash() {
        if (level() instanceof ServerLevel server) releaseMissionChunkTickets(server);
        level().explode(this, getX(), getY() + 2.0, getZ(), 5.0F, Level.ExplosionInteraction.NONE);
        for (Entity p : getPassengers()) {
            p.stopRiding();
            p.hurt(damageSources().explosion(this, null), 14.0F);
        }
        discard();
    }

    // ------------------------------------------------------------------ bomb bay
    private void bayTick() {
        serverDoor = Mth.clamp(serverDoor + (isBayOpen() ? 1.0F : -1.0F) / 12.0F, 0.0F, 1.0F);
        boolean doorsOpen = serverDoor >= 0.85F;
        if (pendingDrop && doorsOpen && --missionDropCooldown <= 0) {
            releaseOne();
            pendingDrop = entityData.get(CALL_MISSION) && !entityData.get(MISSION_DROPPED);
            missionDropCooldown = 6;
        }
        if (isCarpet() && doorsOpen) {
            if (getBombCount() <= 0) {
                entityData.set(CARPET, false);
            } else if (--carpetTimer <= 0) {
                releaseOne();
                carpetTimer = Math.max(4, (int) (getBombKind().length() * 2.0));
            }
        }
        if (isBayOpen() && getBombCount() <= 0 && !isCarpet() && !pendingDrop) {
            if (++closeTimer > 50) {
                entityData.set(BAY_OPEN, false);
                closeTimer = 0;
            }
        } else {
            closeTimer = 0;
        }
    }

    private void releaseOne() {
        int count = getBombCount();
        if (count <= 0 || !(level() instanceof net.minecraft.server.level.ServerLevel sl)) {
            return;
        }
        BombType kind = getBombKind();
        List<BayLayout.Slot> slots = BayLayout.slots(spec().bay, kind);
        if (slots.isEmpty()) {
            if (entityData.get(CALL_MISSION)) {
                entityData.set(MISSION_DROPPED, true);
                pendingDrop = false;
            }
            return;
        }
        BayLayout.Slot slot = slots.get(Math.min(count, slots.size()) - 1);
        Vec3 world = toWorld(new Vector3f((float) slot.x(), (float) slot.y(), (float) slot.z()));
        BombEntity bomb = ModEntities.BOMB.get().create(sl);
        if (bomb == null) {
            return;
        }
        bomb.setKind(kind);
        if (targetMarkerId != null) bomb.setTargetMarker(targetMarkerId);
        bomb.setPos(world.x, world.y, world.z);
        bomb.setYRot(getYRot());
        bomb.setXRot(getXRot());
        bomb.setDeltaMovement(kind.hasParachute() ? new Vec3(0.0, -0.15, 0.0) : lastMove.add(0.0, -0.05, 0.0));
        if (!kind.hasParachute()) {
            if (isRadarLocked() && hasRadarTarget()) {
                bomb.setGuidanceTarget(getRadarTarget());
            } else if (entityData.get(CALL_MISSION)) {
                bomb.setGuidanceTarget(new Vec3(entityData.get(MISSION_X), entityData.get(MISSION_Y),
                        entityData.get(MISSION_Z)));
            }
        }
        if (!sl.addFreshEntity(bomb)) return;
        entityData.set(BOMB_COUNT, count - 1);
        if (entityData.get(CALL_MISSION) && count - 1 <= 0) {
            entityData.set(MISSION_DROPPED, true);
            pendingDrop = false;
        }
        Sounds.play(level(), world.x, world.y, world.z, "block.piston.extend", 1.5F, 0.6F);
    }

    private void updateRadarLock() {
        Player pilot = getControllingPilot();
        if (pilot == null) {
            entityData.set(RADAR_LOCKED, false);
            return;
        }
        Vec3 start = pilot.getEyePosition();
        Vec3 end = start.add(pilot.getLookAngle().scale(768.0));
        net.minecraft.world.phys.BlockHitResult hit = level().clip(new net.minecraft.world.level.ClipContext(
                start, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.ANY, pilot));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            Vec3 target = hit.getLocation();
            entityData.set(RADAR_X, (float) target.x);
            entityData.set(RADAR_Y, (float) target.y);
            entityData.set(RADAR_Z, (float) target.z);
            entityData.set(RADAR_TARGET_FOUND, true);
        } else {
            entityData.set(RADAR_TARGET_FOUND, false);
        }
    }

    /** Model-space point (metres, origin at ground contact) to world position. */
    public Vec3 toWorld(Vector3f model) {
        double pivot = spec().pivotY;
        Quaternionf q = new Quaternionf().rotationYXZ((float) Math.toRadians(-getYRot()),
                (float) Math.toRadians(getXRot()), (float) Math.toRadians(entityData.get(ROLL)));
        Vector3f v = new Vector3f(model.x, model.y - (float) pivot, model.z);
        v.rotate(q);
        return new Vec3(getX() + v.x, getY() + v.y + pivot, getZ() + v.z);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (!hasPassenger(passenger)) {
            return;
        }
        int index = Math.min(getPassengers().indexOf(passenger), spec().seats.length - 1);
        double[] s = spec().seats[Math.max(index, 0)];
        Vec3 eye = toWorld(new Vector3f((float) s[0], (float) s[1], (float) s[2]));
        callback.accept(passenger, eye.x, eye.y - passenger.getEyeHeight(), eye.z);
    }

    // ------------------------------------------------------------------ persistence
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(BOMB_KIND, tag.getInt("BombKind"));
        entityData.set(BOMB_COUNT, tag.getInt("BombCount"));
        entityData.set(THROTTLE, tag.getFloat("Throttle"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("BombKind", entityData.get(BOMB_KIND));
        tag.putInt("BombCount", getBombCount());
        tag.putFloat("Throttle", getThrottle());
    }
}
