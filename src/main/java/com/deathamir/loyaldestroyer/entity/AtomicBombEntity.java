package com.deathamir.loyaldestroyer.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AtomicBombEntity extends Entity {
    private boolean detonated;
    private BombKind kind;

    public AtomicBombEntity(EntityType<? extends AtomicBombEntity> type, Level level) {
        this(type, level, BombKind.FAT_MAN);
    }

    public AtomicBombEntity(EntityType<? extends AtomicBombEntity> type, Level level, BombKind kind) {
        super(type, level);
        this.kind = kind;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        detonated = tag.getBoolean("Detonated");
        String savedKind = tag.getString("BombKind");
        try {
            kind = BombKind.valueOf(savedKind);
        } catch (IllegalArgumentException exception) {
            kind = BombKind.FAT_MAN;
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Detonated", detonated);
        tag.putString("BombKind", kind.name());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || detonated) {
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

        double x = getX();
        double y = getY();
        double z = getZ();
        ServerLevel serverLevel = (ServerLevel) level();

        serverLevel.explode(this, x, y, z, kind.power(), Level.ExplosionInteraction.TNT);

        if (kind.nuclear()) {
            spawnMushroomCloud(serverLevel, x, y, z, kind.cloudScale());
        } else {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 5, 1.5, 0.8, 1.5, 0.02);
            serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 1.0, z,
                    65, 3.2, 1.0, 3.2, 0.035);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 2.0, z,
                    38, 2.5, 1.4, 2.5, 0.025);
        }

        discard();
    }

    private void spawnMushroomCloud(ServerLevel level, double x, double y, double z, double scale) {
        level.sendParticles(ParticleTypes.FLASH, x, y + 1.0, z, 3, 0.8, 0.8, 0.8, 0.0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1.0, z, 8, 2.0, 1.0, 2.0, 0.0);

        int stemHeight = (int) (25.0 * scale);
        for (int height = 1; height <= stemHeight; height += 2) {
            double radius = (1.5 + height * 0.13) * scale;
            for (int angle = 0; angle < 360; angle += 24) {
                double radians = Math.toRadians(angle);
                double px = x + Math.cos(radians) * radius;
                double pz = z + Math.sin(radians) * radius;
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        px, y + height, pz, 6, 0.9 * scale, 1.1 * scale, 0.9 * scale, 0.025);
                level.sendParticles(ParticleTypes.LARGE_SMOKE,
                        px, y + height, pz, 4, 0.7 * scale, 0.9 * scale, 0.7 * scale, 0.018);
            }
        }

        double capY = y + stemHeight + 2.0;
        for (int ring = 1; ring <= 5; ring++) {
            double radius = ring * 2.7 * scale;
            for (int angle = 0; angle < 360; angle += 12) {
                double radians = Math.toRadians(angle);
                double px = x + Math.cos(radians) * radius;
                double pz = z + Math.sin(radians) * radius;
                double py = capY + Math.sin(radians * 2.0) * 1.7 * scale;
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        px, py, pz, 7, 1.5 * scale, 1.2 * scale, 1.5 * scale, 0.02);
                level.sendParticles(ParticleTypes.LARGE_SMOKE,
                        px, py, pz, 5, 1.2 * scale, 1.0 * scale, 1.2 * scale, 0.014);
            }
        }

        for (int i = 0; i < 64; i++) {
            double angle = Math.toRadians(i * 5.625);
            double radius = (5.0 + (i % 8) * 1.6) * scale;
            level.sendParticles(ParticleTypes.CLOUD,
                    x + Math.cos(angle) * radius, y + 0.5, z + Math.sin(angle) * radius,
                    5, 1.3 * scale, 0.35, 1.3 * scale, 0.1);
        }
    }
}
