package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class ExplosionRenderType extends RenderStateShard {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "textures/entity/explosion_cloud.png");
    private static final RenderType CLOUD = RenderType.create(
            "loyaldestroyer:explosion_cloud",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(ExplosionShader::get))
                    .setTextureState(new TextureStateShard(TEXTURE, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(NO_LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false));

    public static RenderType cloud() {
        return CLOUD;
    }

    private ExplosionRenderType() {
        super(null, null, null);
    }
}
