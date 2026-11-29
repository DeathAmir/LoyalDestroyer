package com.deathamir.loyaldestroyer.item;

import com.deathamir.loyaldestroyer.entity.AtomicBombEntity;
import com.deathamir.loyaldestroyer.entity.BombKind;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BombItem extends Item {
    private final BombKind kind;

    public BombItem(BombKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public BombKind getKind() {
        return kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle().normalize();
            AtomicBombEntity bomb = new AtomicBombEntity(ModEntities.ATOMIC_BOMB.get(), level, kind);
            bomb.setPos(player.getX() + look.x * 1.8, player.getEyeY() - 0.25 + look.y * 1.8,
                    player.getZ() + look.z * 1.8);
            bomb.setYRot(player.getYRot());
            bomb.setDeltaMovement(look.scale(0.65).add(0.0, 0.12, 0.0));
            level.addFreshEntity(bomb);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
