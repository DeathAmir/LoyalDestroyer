package com.deathamir.loyaldestroyer.event;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.client.TargetStrikeScreen;
import com.deathamir.loyaldestroyer.item.TargetItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class TargetClientEvents {
    @SubscribeEvent
    public static void onTargetInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof ArmorStand stand)
                || stand.getCustomName() == null
                || !TargetItem.MARKER_NAME.equals(stand.getCustomName().getString())
                || !event.getEntity().isShiftKeyDown()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        Minecraft minecraft = Minecraft.getInstance();
        int targetEntityId = stand.getId();
        net.minecraft.core.BlockPos targetPos = stand.blockPosition();
        minecraft.execute(() -> minecraft.setScreen(new TargetStrikeScreen(targetEntityId, targetPos)));
    }

    private TargetClientEvents() {
    }
}