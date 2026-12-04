package com.deathamir.loyaldestroyer.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;

public final class TargetItem extends Item {
    public static final String MARKER_NAME = "LOYALDESTROYER_TARGET_MARKER";

    public TargetItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            ArmorStand marker = EntityType.ARMOR_STAND.create(level);
            if (marker == null) return InteractionResult.FAIL;
            marker.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            marker.setYRot(context.getHorizontalDirection().toYRot());
            marker.setShowArms(true);
            marker.setNoBasePlate(true);
            marker.setCustomName(Component.literal(MARKER_NAME));
            marker.setCustomNameVisible(true);
            marker.setGlowingTag(true);
            marker.getPersistentData().putBoolean("LoyalDestroyerTarget", true);
            if (!level.addFreshEntity(marker)) return InteractionResult.FAIL;
            if (!context.getPlayer().getAbilities().instabuild) context.getItemInHand().shrink(1);
            context.getPlayer().displayClientMessage(Component.translatable("message.loyaldestroyer.target_placed",
                    pos.getX(), pos.getY(), pos.getZ()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}