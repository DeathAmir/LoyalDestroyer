package com.deathamir.loyaldestroyer.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

public final class CloudRenderTypes extends RenderStateShard {
    private static final RenderType SMOKE = create("loyaldestroyer:cloud_smoke", TRANSLUCENT_TRANSPARENCY);
    private static final RenderType ADDITIVE = create("loyaldestroyer:cloud_additive", ADDITIVE_TRANSPARENCY);

    private static RenderType create(String name, TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1 << 20, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CloudShader::get))
                        .setTextureState(NO_TEXTURE)
                        .setTransparencyState(transparency)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setLightmapState(NO_LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .createCompositeState(false));
    }

    public static RenderType smoke() {
        return SMOKE;
    }

    public static RenderType additive() {
        return ADDITIVE;
    }

    private CloudRenderTypes() {
        super(null, null, null);
    }
}
