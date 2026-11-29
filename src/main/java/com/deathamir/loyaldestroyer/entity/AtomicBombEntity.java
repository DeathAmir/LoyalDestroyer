package com.deathamir.loyaldestroyer.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AtomicBombEntity extends Entity {
    private static final EntityDataAccessor<Boolean> DETONATED =
            SynchedEntityData.defineId(AtomicBombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> VISUAL_AGE =
            SynchedEntityData.defineId(AtomicBombEntity.class, EntityDataSerializers.INT);
    private boolean detonated;
    private BombKind kind;
    private int visualAge;

    public AtomicBombEntity(EntityType<? extends AtomicBombEntity> type, Level level) {
        this(type, level, BombKind.FAT_MAN);
    }

    public AtomicBombEntity(EntityType<? extends AtomicBombEntity> type, Level level, BombKind kind) {
        super(type, level);
        this.kind = kind;
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DETONATED, false);
        builder.define(VISUAL_AGE, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        detonated = tag.getBoolean("Detonated");
        entityData.set(DETONATED, detonated);
        visualAge = tag.getInt("VisualAge");
        entityData.set(VISUAL_AGE, visualAge);
        String savedKind = tag.getString("BombKind");
        try {
            kind = BombKind.valueOf(savedKind);
        } catch (IllegalArgumentException exception) {
            kind = BombKind.FAT_MAN;
        }
        refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Detonated", detonated);
        tag.putInt("VisualAge", visualAge);
        tag.putString("BombKind", kind.name());
    }

    public boolean isDetonated() {
        return detonated || entityData.get(DETONATED);
    }

    public int getVisualAge() {
        return entityData.get(VISUAL_AGE);
    }

    public BombKind getKind() {
        return kind;
    }

    public boolean isNuclear() {
        return kind.nuclear();
    }

    public float getCloudScale() {
        return kind.cloudScale();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (kind) {
            case FAT_MAN -> EntityDimensions.scalable(1.7F, 3.25F);
            case LITTLE_BOY -> EntityDimensions.scalable(0.85F, 3.2F);
            case TSAR_BOMBA -> EntityDimensions.scalable(2.75F, 8.15F);
            case GBU_57_MOP -> EntityDimensions.scalable(1.86F, 6.2F);
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (detonated) {
            tickExplosionVisuals((ServerLevel) level());
            if (visualAge >= (kind.nuclear() ? 150 : 48)) {
                discard();
            }
            return;
        }

        Vec3 motion = getDeltaMovement();
        setDeltaMovement(motion.x * 0.99, Math.max(motion.y - 0.04, -1.5), motion.z * 0.99);
        move(MoverType.SELF, getDeltaMovement());

        if (onGround() || horizontalCollision || verticalCollision || tickCount > 240) {
            detonate();
        }
    }

    private void detonate() {
        if (detonated || level().isClientSide) {
            return;
        }
        detonated = true;
        entityData.set(DETONATED, true);
        visualAge = 0;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);

        double x = getX();
        double y = getY();
        double z = getZ();
        ServerLevel serverLevel = (ServerLevel) level();
        serverLevel.explode(this, x, y, z, kind.power(), Level.ExplosionInteraction.TNT);

        serverLevel.sendParticles(ParticleTypes.FLASH, x, y + 1.0, z, 1, 0.0, 0.0, 0.0, 0.0);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1.0, z, 1, 0.0, 0.0, 0.0, 0.0);
        serverLevel.sendParticles(ParticleTypes.FLAME, x, y + 1.0, z, 90, 5.0, 2.0, 5.0, 0.22);
        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 2.0, z, 70, 4.0, 2.5, 4.0, 0.09);
        serverLevel.sendParticles(ParticleTypes.CLOUD, x, y + 0.5, z, 45, 5.0, 0.4, 5.0, 0.16);
    }

    private void tickExplosionVisuals(ServerLevel level) {
        visualAge++;
        if (visualAge % 2 == 0) {
            entityData.set(VISUAL_AGE, visualAge);
        }
        double x = getX();
        double y = getY();
        double z = getZ();

        if (!kind.nuclear()) {
            if (visualAge < 38 && visualAge % 2 == 0) {
                double radius = 2.0 + visualAge * 0.28;
                emitRing(level, x, y + 0.3, z, radius, 28, ParticleTypes.FLAME, 1, 0.2);
                emitRing(level, x, y + visualAge * 0.12, z, radius * 0.72, 22,
                        ParticleTypes.LARGE_SMOKE, 2, 0.07);
            }
            if (visualAge % 3 == 0 && visualAge < 45) {
                level.sendParticles(ParticleTypes.SMOKE, x, y + visualAge * 0.18, z,
                        18, 2.8, 1.1, 2.8, 0.045);
            }
            return;
        }

        double scale = kind.cloudScale();
        if (visualAge < 24 && visualAge % 2 == 0) {
            double radius = (2.5 + visualAge * 0.95) * scale;
            emitRing(level, x, y + visualAge * 0.15, z, radius, 40,
                    ParticleTypes.FLAME, 2, 0.18 * scale);
            emitRing(level, x, y + visualAge * 0.2, z, radius * 0.78, 32,
                    ParticleTypes.CLOUD, 2, 0.13 * scale);
        }

        if (visualAge >= 5 && visualAge <= 112 && visualAge % 3 == 0) {
            double rise = Math.min(visualAge * 0.92, 82.0 * scale);
            double stemRadius = (2.0 + visualAge * 0.055) * scale;
            emitSmokeRing(level, x, y + rise, z, stemRadius, 24, scale);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    x, y + rise * 0.55, z, 16, stemRadius * 0.45, 2.2 * scale,
                    stemRadius * 0.45, 0.035);
        }

        if (visualAge >= 24 && visualAge <= 138 && visualAge % 3 == 0) {
            double capProgress = Math.min(1.0, (visualAge - 20.0) / 75.0);
            double capY = y + (25.0 + capProgress * 45.0) * scale;
            double capRadius = (5.0 + capProgress * 24.0) * scale;
            for (int ring = 0; ring < 4; ring++) {
                double ringRadius = capRadius * (0.32 + ring * 0.23);
                double ringY = capY + Math.sin(ring * 1.4 + visualAge * 0.045) * 2.0 * scale;
                emitSmokeRing(level, x, ringY, z, ringRadius, 28, scale);
            }
            level.sendParticles(ParticleTypes.CLOUD, x, capY, z, 22,
                    capRadius * 0.72, 3.5 * scale, capRadius * 0.72, 0.025);
        }

        if (visualAge > 55 && visualAge % 7 == 0) {
            double falloutRadius = (12.0 + visualAge * 0.22) * scale;
            emitRing(level, x, y + 1.5, z, falloutRadius, 36,
                    ParticleTypes.CLOUD, 2, 0.08);
        }
    }

    private void emitSmokeRing(ServerLevel level, double x, double y, double z,
                               double radius, int points, double scale) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            double wobble = 1.0 + Math.sin(angle * 5.0 + visualAge * 0.09) * 0.12;
            double px = x + Math.cos(angle) * radius * wobble;
            double pz = z + Math.sin(angle) * radius * wobble;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, y, pz,
                    2, 0.65 * scale, 1.0 * scale, 0.65 * scale, 0.012);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, px, y + 0.4 * scale, pz,
                    1, 0.5 * scale, 0.8 * scale, 0.5 * scale, 0.009);
        }
    }

    private void emitRing(ServerLevel level, double x, double y, double z, double radius,
                          int points, net.minecraft.core.particles.ParticleOptions particle,
                          int count, double speed) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            level.sendParticles(particle, x + Math.cos(angle) * radius, y,
                    z + Math.sin(angle) * radius, count, 0.18, 0.3, 0.18, speed);
        }
    }
}
