package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import com.deathamir.loyaldestroyer.network.AircraftInputPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Pilot input, camera distance for the giant bombers, and explosion camera shake. */
@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static byte lastThrottle;
    private static int sinceSent;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !(player.getVehicle() instanceof AircraftEntity aircraft)
                || aircraft.getControllingPilot() != player) {
            lastThrottle = 0;
            return;
        }
        if (!aircraft.onGround()) {
            mc.options.keyShift.setDown(false); // no accidental bail-out in flight
        }
        byte throttle = 0;
        if (mc.options.keyUp.isDown()) {
            throttle += 1;
        }
        if (mc.options.keyDown.isDown()) {
            throttle -= 1;
        }
        byte action = AircraftInputPayload.NONE;
        if (LoyalDestroyerClient.DROP.consumeClick()) {
            action = AircraftInputPayload.DROP;
        } else if (LoyalDestroyerClient.CARPET.consumeClick()) {
            action = AircraftInputPayload.CARPET;
        } else if (LoyalDestroyerClient.BAY.consumeClick()) {
            action = AircraftInputPayload.BAY;
        } else if (LoyalDestroyerClient.GEAR.consumeClick()) {
            action = AircraftInputPayload.GEAR;
        } else if (LoyalDestroyerClient.DISMOUNT.consumeClick()) {
            action = AircraftInputPayload.DISMOUNT;
        } else if (LoyalDestroyerClient.RADAR.consumeClick()) {
            action = AircraftInputPayload.RADAR;
        }
        sinceSent++;
        if (action != AircraftInputPayload.NONE || throttle != lastThrottle || sinceSent >= 4) {
            PacketDistributor.sendToServer(new AircraftInputPayload(aircraft.getId(), throttle, action));
            lastThrottle = throttle;
            sinceSent = 0;
        }
    }

    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (event.getCamera().getEntity().getVehicle() instanceof AircraftEntity aircraft) {
            event.setDistance((float) aircraft.spec().cameraDistance);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        double amp = BlastClientEffects.shake((float) event.getPartialTick());
        if (amp > 0.01) {
            double time = (System.nanoTime() / 1.0E6) * 0.045;
            event.setYaw(event.getYaw() + (float) (Math.sin(time * 1.7) * amp));
            event.setPitch(event.getPitch() + (float) (Math.sin(time * 2.3 + 1.0) * amp * 0.8));
            event.setRoll(event.getRoll() + (float) (Math.sin(time * 1.1 + 2.0) * amp * 0.5));
        }
    }

    private ClientEvents() {
    }
}
