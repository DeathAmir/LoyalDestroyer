package com.deathamir.loyaldestroyer.entity;

import com.deathamir.loyaldestroyer.item.BombItem;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
    private float flightSpeed;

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
        flightSpeed = tag.getFloat("FlightSpeed");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("InstalledBombKind", entityData.get(BOMB_KIND));
        tag.putInt("InstalledBombCount", entityData.get(BOMB_COUNT));
        tag.putFloat("FlightSpeed", flightSpeed);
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
            Vec3 seatOffset = getLookAngle().scale(8.2);
            moveFunction.accept(passenger, getX() + seatOffset.x, getY() + 3.2 + seatOffset.y,
                    getZ() + seatOffset.z);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        if (held.getItem() instanceof BombItem bombItem && player.isShiftKeyDown()) {
            if (level().isClientSide) {
                return InteractionResult.SUCCESS;
            }

            int room = 64 - getInstalledBombCount();
            if (room <= 0) {
                player.displayClientMessage(Component.literal("Bomb bay is full"), true);
                return InteractionResult.CONSUME;
            }
            if (hasBombs() && getInstalledBombKind() != bombItem.getKind()) {
                player.displayClientMessage(Component.literal("Remove the current bomb type first"), true);
                return InteractionResult.CONSUME;
            }

            int loaded = Math.min(room, held.getCount());
            entityData.set(BOMB_KIND, bombItem.getKind().ordinal());
            entityData.set(BOMB_COUNT, getInstalledBombCount() + loaded);
            if (!player.getAbilities().instabuild) {
                held.shrink(loaded);
            }
            player.displayClientMessage(Component.literal(
                    loaded + " " + bombItem.getKind().name().replace('_', ' ') + " loaded  |  Total: "
                            + getInstalledBombCount()), true);
            return InteractionResult.CONSUME;
        }

        if (getPassengers().isEmpty()) {
            if (!level().isClientSide) {
                if (player.startRiding(this)) {
                    player.displayClientMessage(Component.literal("Pilot seat occupied"), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        return InteractionResult.PASS;
    }

    public void dropBomb(Player player) {
        if (player != getControllingPassenger()) {
            return;
        }
        if (!hasBombs()) {
            player.displayClientMessage(Component.literal("No bombs loaded"), true);
            return;
        }
        releaseBomb();
        player.displayClientMessage(Component.literal(
                getInstalledBombKind().name().replace('_', ' ') + " released  |  Remaining: "
                        + getInstalledBombCount()), true);
    }

    private void releaseBomb() {
        if (!hasBombs() || level().isClientSide) {
            return;
        }
        AtomicBombEntity bomb = new AtomicBombEntity(ModEntities.ATOMIC_BOMB.get(), level(), getInstalledBombKind());
        bomb.setPos(getX(), getY() - 2.1, getZ());
        bomb.setYRot(getYRot());
        bomb.setDeltaMovement(getDeltaMovement().scale(0.55).add(0.0, -0.18, 0.0));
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
            setXRot(pilot.getXRot() * 0.72F);
            float targetSpeed = pilot.isSprinting() ? 1.55F : 1.08F;
            flightSpeed = Math.min(targetSpeed, flightSpeed + 0.018F);
            Vec3 forward = pilot.getLookAngle().normalize();
            setDeltaMovement(forward.scale(flightSpeed));
        } else {
            flightSpeed *= 0.985F;
            setDeltaMovement(getDeltaMovement().scale(0.985));
        }
        move(MoverType.SELF, getDeltaMovement());
        if (horizontalCollision || verticalCollision) {
            setDeltaMovement(getDeltaMovement().scale(0.35));
            flightSpeed *= 0.5F;
        }
    }
}
