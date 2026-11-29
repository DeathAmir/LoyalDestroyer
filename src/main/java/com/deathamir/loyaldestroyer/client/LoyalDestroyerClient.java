package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.client.model.AtomicBombModel;
import com.deathamir.loyaldestroyer.client.model.BomberModel;
import com.deathamir.loyaldestroyer.client.renderer.AtomicBombRenderer;
import com.deathamir.loyaldestroyer.client.renderer.BomberRenderer;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LoyalDestroyerClient {
    public static final ModelLayerLocation BOMBER_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "bomber"), "main");
    public static final ModelLayerLocation BOMB_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "atomic_bomb"), "main");

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BOMBER_LAYER, BomberModel::createBodyLayer);
        event.registerLayerDefinition(BOMB_LAYER, AtomicBombModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOMBER.get(), BomberRenderer::new);
        event.registerEntityRenderer(ModEntities.ATOMIC_BOMB.get(), AtomicBombRenderer::new);
    }

    private LoyalDestroyerClient() {
    }
}
