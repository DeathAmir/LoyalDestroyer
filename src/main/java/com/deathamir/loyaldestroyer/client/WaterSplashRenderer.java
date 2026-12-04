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
        return true;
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
        float rise = smooth(0.0F, 9.0F, t);
        float fall = 1.0F - smooth(18.0F, 43.0F, t);
        pose.pushPose();
        VertexConsumer consumer = buffers.getBuffer(CloudRenderTypes.smoke());
        CloudGeo geo = new CloudGeo(consumer, pose.last(), 32);

        CloudGeo.Rings jet = new CloudGeo.Rings(24);
        for (int i = 0; i < 24; i++) {
            float f = i / 23.0F;
            float height = f * (17.0F * rise + 1.0F);
            float radius = (0.45F + 2.3F * f) * (1.0F - 0.46F * f) * fall + 0.08F;
            float sway = Mth.sin(t * 0.22F + f * 8.0F) * f * 0.9F;
            jet.set(i, radius, height, sway, Mth.cos(t * 0.18F + f * 7.0F) * f * 0.7F,
                    0.35F + 0.5F * f, 0.88F * fade * rise);
        }
        geo.lathe(jet, CloudGeo.WATER, 0.0F, t * 0.035F, 2.2F);

        CloudGeo.Rings crown = new CloudGeo.Rings(13);
        for (int i = 0; i < 13; i++) {
            float a = (float) (Math.PI * i / 12.0);
            float r = 2.0F + 3.6F * Mth.sin(a);
            float h = 2.0F + 3.0F * Mth.cos(a) + rise * 2.0F;
            crown.set(i, r * fall, h, 0.0F, 0.0F, 0.72F, 0.82F * fade * fall);
        }
        geo.lathe(crown, CloudGeo.WATER, 0.0F, t * 0.02F, 1.8F);

        CloudGeo.Rings base = new CloudGeo.Rings(7);
        float spread = 2.0F + t * 0.22F;
        for (int i = 0; i < 7; i++) {
            float f = i / 6.0F;
            base.set(i, spread * (0.35F + f * 0.65F), 0.25F + f * 1.2F,
                    0.0F, 0.0F, 0.2F, 0.65F * fade * (1.0F - smooth(20.0F, 48.0F, t)));
        }
        geo.lathe(base, CloudGeo.WATER, 0.0F, t * 0.025F, 1.0F);
        pose.popPose();
    }
}
