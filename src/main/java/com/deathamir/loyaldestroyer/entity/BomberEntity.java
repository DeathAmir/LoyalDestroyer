package com.deathamir.loyaldestroyer.entity;

import com.deathamir.loyaldestroyer.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BomberEntity extends Entity {
    private boolean bombReleased;

    public BomberEntity(EntityType<? extends BomberEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        bombReleased = tag.getBoolean("BombReleased");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("BombReleased", bombReleased);
    }

    public boolean hasDroppedBomb() {
        return bombReleased;
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        float yaw = getYRot();
        double radians = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(radians), 0.0, Math.cos(radians));
        setDeltaMovement(forward.scale(0.48).add(0.0, 0.008, 0.0));
        move(MoverType.SELF, getDeltaMovement());

        if (!level().isClientSide && !bombReleased && tickCount >= 80) {
            AtomicBombEntity bomb = new AtomicBombEntity(ModEntities.ATOMIC_BOMB.get(), level());
            bomb.setPos(getX(), getY() - 1.35, getZ());
            bomb.setYRot(getYRot());
            bomb.setDeltaMovement(0.0, -0.18, 0.0);
            level().addFreshEntity(bomb);
            bombReleased = true;
        }

        if (tickCount >= 170) {
            discard();
        }
    }
}
