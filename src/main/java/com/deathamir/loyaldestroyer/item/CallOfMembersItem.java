package com.deathamir.loyaldestroyer.item;

import com.deathamir.loyaldestroyer.client.CallMembersScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class CallOfMembersItem extends Item {
    public CallOfMembersItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            net.neoforged.fml.DistExecutor.unsafeRunWhenOn(net.neoforged.api.distmarker.Dist.CLIENT,
                    () -> () -> net.minecraft.client.Minecraft.getInstance().setScreen(new CallMembersScreen()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
