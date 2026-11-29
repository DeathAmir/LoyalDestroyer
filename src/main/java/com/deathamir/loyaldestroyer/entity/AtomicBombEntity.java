package com.deathamir.loyaldestroyer.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class AtomicBombEntity extends Entity {
    private boolean detonated;

    public AtomicBombEntity(EntityType<? extends AtomicBombEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        detonated = tag.getBoolean("Detonated");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Detonated", detonated);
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

        if (onGround() || horizontalCollision || verticalCollision || tickCount > 180) {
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
        serverLevel.explode(this, x, y, z, 18.0F, Level.ExplosionInteraction.TNT);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 4, 1.2, 0.8, 1.2, 0.0);
        serverLevel.sendParticles(ParticleTypes.FLASH, x, y + 1.0, z, 2, 0.5, 0.5, 0.5, 0.0);

        for (int height = 1; height <= 18; height += 2) {
            double radius = 1.2 + height * 0.16;
            for (int angle = 0; angle < 360; angle += 30) {
                double radians = Math.toRadians(angle);
                double px = x + Math.cos(radians) * radius;
                double pz = z + Math.sin(radians) * radius;
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        px, y + height, pz, 5, 0.8, 1.0, 0.8, 0.025);
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        px, y + height, pz, 3, 0.7, 0.8, 0.7, 0.015);
            }
        }

        double capY = y + 19.0;
        for (int ring = 1; ring <= 4; ring++) {
            double radius = ring * 2.8;
            for (int angle = 0; angle < 360; angle += 15) {
                double radians = Math.toRadians(angle);
                double px = x + Math.cos(radians) * radius;
                double pz = z + Math.sin(radians) * radius;
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        px, capY + Math.sin(radians * 2.0) * 1.4, pz,
                        7, 1.4, 1.2, 1.4, 0.018);
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        px, capY, pz, 5, 1.2, 1.0, 1.2, 0.012);
            }
        }

        for (int i = 0; i < 48; i++) {
            double angle = Math.toRadians(i * 7.5);
            double radius = 5.0 + (i % 6) * 1.8;
            Vec3 point = new Vec3(x + Math.cos(angle) * radius, y + 0.4, z + Math.sin(angle) * radius);
            serverLevel.sendParticles(ParticleTypes.CLOUD, point.x, point.y, point.z, 8, 1.2, 0.3, 1.2, 0.12);
        }

        discard();
    }
}
