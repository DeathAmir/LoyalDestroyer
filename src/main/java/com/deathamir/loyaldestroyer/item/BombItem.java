package com.deathamir.loyaldestroyer.item;

import com.deathamir.loyaldestroyer.entity.BombKind;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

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
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }
}
