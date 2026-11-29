package com.deathamir.loyaldestroyer.item;

import com.deathamir.loyaldestroyer.entity.BomberEntity;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BomberItem extends Item {
    public BomberItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 direction = player.getLookAngle().normalize();
            BomberEntity bomber = new BomberEntity(ModEntities.BOMBER.get(), level);
            bomber.setPos(player.getX() + direction.x * 5.0, player.getY() + 1.0,
                    player.getZ() + direction.z * 5.0);
            bomber.setYRot(player.getYRot());
            bomber.setXRot(0.0F);
            bomber.setDeltaMovement(direction.scale(0.04));
            level.addFreshEntity(bomber);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
