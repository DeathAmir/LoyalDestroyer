package com.deathamir.loyaldestroyer.entity;

import com.deathamir.loyaldestroyer.item.BombItem;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BomberEntity extends Entity {
    private static final EntityDataAccessor<Integer> BOMB_KIND =
            SynchedEntityData.defineId(BomberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOMB_COUNT =
            SynchedEntityData.defineId(BomberEntity.class, EntityDataSerializers.INT);

    public BomberEntity(EntityType<? extends BomberEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOMB_KIND, BombKind.FAT_MAN.ordinal());
        builder.define(BOMB_COUNT, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        int kind = tag.getInt("InstalledBombKind");
        entityData.set(BOMB_KIND, Math.max(0, Math.min(BombKind.values().length - 1, kind)));
        entityData.set(BOMB_COUNT, Math.max(0, tag.getInt("InstalledBombCount")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("InstalledBombKind", entityData.get(BOMB_KIND));
        tag.putInt("InstalledBombCount", entityData.get(BOMB_COUNT));
    }

    public BombKind getInstalledBombKind() {
        int index = entityData.get(BOMB_KIND);
        return BombKind.values()[Math.max(0, Math.min(BombKind.values().length - 1, index))];
    }

    public int getInstalledBombCount() {
        return entityData.get(BOMB_COUNT);
    }

    public boolean hasBombs() {
        return getInstalledBombCount() > 0;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (hasPassenger(passenger)) {
            moveFunction.accept(passenger, getX(), getY() + 1.15, getZ() - 0.35);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof BombItem bombItem) {
            if (!level().isClientSide) {
                int room = 64 - getInstalledBombCount();
                if (room <= 0 || (hasBombs() && getInstalledBombKind() != bombItem.getKind())) {
                    return InteractionResult.FAIL;
                }
                int loaded = Math.min(room, held.getCount());
                entityData.set(BOMB_KIND, bombItem.getKind().ordinal());
                entityData.set(BOMB_COUNT, getInstalledBombCount() + loaded);
                if (!player.getAbilities().instabuild) {
                    held.shrink(loaded);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (held.isEmpty() && getPassengers().isEmpty()) {
            if (!level().isClientSide) {
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (player == getControllingPassenger() && held.isEmpty()) {
            if (!hasBombs()) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide) {
                releaseBomb();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    public void dropBomb(Player player) {
        if (player == getControllingPassenger()) {
            releaseBomb();
        }
    }

    private void releaseBomb() {
        if (!hasBombs() || level().isClientSide) {
            return;
        }
        AtomicBombEntity bomb = new AtomicBombEntity(ModEntities.ATOMIC_BOMB.get(), level(), getInstalledBombKind());
        bomb.setPos(getX(), getY() - 1.45, getZ());
        bomb.setYRot(getYRot());
        bomb.setDeltaMovement(getDeltaMovement().scale(0.7).add(0.0, -0.22, 0.0));
        level().addFreshEntity(bomb);
        entityData.set(BOMB_COUNT, getInstalledBombCount() - 1);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        LivingEntity pilot = getControllingPassenger();
        if (pilot != null) {
            setYRot(pilot.getYRot());
            setXRot(pilot.getXRot() * 0.7F);
            float throttle = pilot.isSprinting() ? 1.25F : 0.82F;
            setDeltaMovement(pilot.getLookAngle().normalize().scale(throttle));
        } else {
            setDeltaMovement(getDeltaMovement().scale(0.96).add(0.0, 0.004, 0.0));
        }
        move(MoverType.SELF, getDeltaMovement());
        if (horizontalCollision || verticalCollision) {
            setDeltaMovement(getDeltaMovement().scale(0.35));
        }
    }
}
