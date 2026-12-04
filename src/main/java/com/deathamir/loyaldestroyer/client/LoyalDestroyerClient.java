package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LoyalDestroyerClient {
    private static final String CATEGORY = "key.categories.loyaldestroyer";
    public static final KeyMapping DROP = key("drop_bomb", GLFW.GLFW_KEY_G);
    public static final KeyMapping CARPET = key("carpet_bombing", GLFW.GLFW_KEY_H);
    public static final KeyMapping BAY = key("bay_doors", GLFW.GLFW_KEY_B);
    public static final KeyMapping GEAR = key("landing_gear", GLFW.GLFW_KEY_R);
    public static final KeyMapping DISMOUNT = key("leave_aircraft", GLFW.GLFW_KEY_X);
    public static final KeyMapping RADAR = key("radar_lock", GLFW.GLFW_KEY_T);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.loyaldestroyer." + name, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(DROP);
        event.register(CARPET);
        event.register(BAY);
        event.register(GEAR);
        event.register(DISMOUNT);
        event.register(RADAR);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.B29.get(), AircraftRenderer::new);
        event.registerEntityRenderer(ModEntities.B52H.get(), AircraftRenderer::new);
        event.registerEntityRenderer(ModEntities.BOMB.get(), BombRenderer::new);
        event.registerEntityRenderer(ModEntities.BLAST.get(), BlastRenderer::new);
        event.registerEntityRenderer(ModEntities.WATER_SPLASH.get(), WaterSplashRenderer::new);
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ObjModels.clear());
    }

    @SubscribeEvent
    public static void registerItems(RegisterClientExtensionsEvent event) {
        IClientItemExtensions ext = new IClientItemExtensions() {
            private LoyalItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new LoyalItemRenderer();
                }
                return renderer;
            }
        };
        event.registerItem(ext, ModItems.B29.get(), ModItems.B52H.get(), ModItems.LITTLE_BOY.get(),
                ModItems.FAT_MAN.get(), ModItems.TSAR_BOMBA.get(), ModItems.GBU_57_MOP.get());
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "blast_flash"),
                (gui, delta) -> {
                    double f = BlastClientEffects.flash(delta.getGameTimeDeltaPartialTick(true));
                    if (f > 0.01) {
                        int a = (int) (Math.min(1.0, f) * 255.0);
                        gui.fill(0, 0, gui.guiWidth(), gui.guiHeight(), (a << 24) | 0xFFF2D6);
                    }
                });
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "radar_lock"),
                (gui, delta) -> {
                    net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                    if (mc.player != null && mc.player.getVehicle() instanceof AircraftEntity aircraft
                            && aircraft.isRadarLocked()) {
                        int x = gui.guiWidth() / 2;
                        int y = gui.guiHeight() / 2;
                        gui.drawString(mc.font, aircraft.hasRadarTarget() ? "RADAR  •  TARGET LOCKED"
                                : "RADAR  •  SCANNING", x - 58, y + 28,
                                aircraft.hasRadarTarget() ? 0xFF75F3B1 : 0xFFFFD166, true);
                        net.minecraft.world.phys.Vec3 p = aircraft.getRadarTarget();
                        if (aircraft.hasRadarTarget() && p.lengthSqr() > 0.001) {
                            gui.drawString(mc.font, String.format("X %.0f  Y %.0f  Z %.0f", p.x, p.y, p.z),
                                    x - 62, y + 40, 0xFFE0F5FF, false);
                        }
                        int rx = 82;
                        int ry = 82;
                        gui.fill(12, 12, 152, 152, 0xA908171D);
                        gui.fill(12, 12, 152, 14, 0xFF53D7C2);
                        gui.drawString(mc.font, "TACTICAL RADAR", 22, 20, 0xFF9CFCE7, false);
                        int cx = 82;
                        int cy = 86;
                        for (int radius : new int[]{54, 38, 22}) {
                            for (int dy = -radius; dy <= radius; dy++) {
                                int outer = (int) Math.sqrt(radius * radius - dy * dy);
                                int inner = (int) Math.sqrt(Math.max(0, (radius - 1) * (radius - 1) - dy * dy));
                                gui.fill(cx - outer, cy + dy, cx - inner, cy + dy + 1, 0x9953D7C2);
                                gui.fill(cx + inner, cy + dy, cx + outer + 1, cy + dy + 1, 0x9953D7C2);
                            }
                        }
                        gui.fill(cx, cy - 54, cx + 1, cy + 55, 0x6653D7C2);
                        gui.fill(cx - 54, cy, cx + 55, cy + 1, 0x6653D7C2);
                        long sweep = System.currentTimeMillis() / 18L;
                        double angle = (sweep % 360L) * Math.PI / 180.0;
                        int sx = cx + (int) (Math.cos(angle) * 50.0);
                        int sy = cy + (int) (Math.sin(angle) * 50.0);
                        gui.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
                        gui.fill(sx - 2, sy - 2, sx + 2, sy + 2, 0xFF53D7C2);
                        if (aircraft.hasRadarTarget() && p.lengthSqr() > 0.001) {
                            double dx = p.x - aircraft.getX();
                            double dz = p.z - aircraft.getZ();
                            double scale = Math.min(1.0, Math.sqrt(dx * dx + dz * dz) / 768.0);
                            int tx = cx + (int) (dx / Math.max(1.0, Math.sqrt(dx * dx + dz * dz)) * scale * 48.0);
                            int ty = cy + (int) (dz / Math.max(1.0, Math.sqrt(dx * dx + dz * dz)) * scale * 48.0);
                            gui.fill(tx - 3, ty - 3, tx + 4, ty + 4, 0xFFFFD166);
                        }
                    }
                });
    }

    private LoyalDestroyerClient() {
    }
}
