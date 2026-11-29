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
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, value = Dist.CLIENT)
public final class BomberControls {
    private static boolean shiftWasDown;

    private BomberControls() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            shiftWasDown = false;
            return;
        }

        if (minecraft.player.getVehicle() instanceof BomberEntity bomber) {
            long window = minecraft.getWindow().getWindow();
            boolean shiftDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

            if (shiftDown && !shiftWasDown) {
                PacketDistributor.sendToServer(new BomberActionPayload(bomber.getId()));
            }
            shiftWasDown = shiftDown;
            minecraft.options.keyShift.setDown(false);
        } else {
            shiftWasDown = false;
        }

        if (LoyalDestroyerClient.DROP_BOMB.consumeClick()
                && minecraft.player.getVehicle() instanceof BomberEntity bomber) {
            PacketDistributor.sendToServer(new BomberActionPayload(bomber.getId()));
        }
    }
}
