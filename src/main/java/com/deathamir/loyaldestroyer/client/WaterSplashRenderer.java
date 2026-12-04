package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.entity.WaterSplashEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class WaterSplashRenderer extends EntityRenderer<WaterSplashEntity> {
    private static final ResourceLocation NONE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    public WaterSplashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(WaterSplashEntity entity) {
        return NONE;
    }

    @Override
    public boolean shouldRender(WaterSplashEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBox().inflate(12.0, 6.0, 12.0));
    }

    private static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void render(WaterSplashEntity entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (CloudShader.get() == null) {
            return;
        }
        float t = entity.tickCount + partial;
        float fade = 1.0F - smooth(34.0F, 54.0F, t);
        float fall = 1.0F - smooth(20.0F, 48.0F, t);
        pose.pushPose();
        VertexConsumer consumer = buffers.getBuffer(CloudRenderTypes.smoke());
        CloudGeo geo = new CloudGeo(consumer, pose.last(), 32);

        CloudGeo.Rings base = new CloudGeo.Rings(7);
        float spread = 1.4F + t * 0.18F;
        for (int i = 0; i < 7; i++) {
            float f = i / 6.0F;
            base.set(i, spread * (0.35F + f * 0.65F), 0.12F + f * 0.18F,
                    0.0F, 0.0F, 0.2F, 0.65F * fade * (1.0F - smooth(20.0F, 48.0F, t)));
        }
        geo.lathe(base, CloudGeo.WATER, 0.0F, t * 0.025F, 1.0F);
        pose.popPose();
    }
}
