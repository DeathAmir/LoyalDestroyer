package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.BomberEntity;
import com.deathamir.loyaldestroyer.network.BomberActionPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, value = Dist.CLIENT)
public final class BomberControls {
    private BomberControls() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        if (LoyalDestroyerClient.DROP_BOMB.consumeClick()
                && minecraft.player.getVehicle() instanceof BomberEntity bomber) {
            PacketDistributor.sendToServer(new BomberActionPayload(bomber.getId()));
        }
    }
}
