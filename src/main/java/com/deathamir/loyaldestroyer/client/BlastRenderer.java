package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.entity.BlastEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Real-time mushroom cloud: every part (fireball, stem, rolling torus cap, dome, base surge, shock ring) is a
 * procedural surface of revolution shaded by the nuke_cloud OpenGL shader. The GBU-57 gets a dust plume instead.
 */
public class BlastRenderer extends EntityRenderer<BlastEntity> {
    private static final ResourceLocation NONE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    public BlastRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BlastEntity entity) {
        return NONE;
    }

    @Override
    public boolean shouldRender(BlastEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        float k = 1.0F - x;
        return 1.0F - k * k * k;
    }

    private static float ss(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void render(BlastEntity e, float entityYaw, float partial, PoseStack ps, MultiBufferSource buffer,
                       int light) {
        if (CloudShader.get() == null) {
            return;
        }
        BombType kind = e.getKind();
        float t = e.tickCount + partial;
        float base = e.getBaseY() - (float) e.getY();
        ps.pushPose();
        ps.translate(0.0, base, 0.0);
        float burstY = -base;
        float radius = (float) e.radius();
        float front = Math.min(radius, t * (float) kind.wavefrontSpeed());
        if (kind.nuclear()) {
            nuclear(e, kind, t, burstY, radius, front, ps, buffer);
        } else {
            plume(kind, t, radius, front, ps, buffer);
        }
        ps.popPose();
    }

    // ------------------------------------------------------------------ nuclear
    private void nuclear(BlastEntity e, BombType kind, float t, float burstY, float radius, float front,
                         PoseStack ps, MultiBufferSource buffer) {
        float s = (float) kind.cloudScale() * e.getScale();
        float h = 190.0F * s;
        float fade = 1.0F - ss(640.0F, 760.0F, t);
        float diss = ss(420.0F, 740.0F, t);
        float rise = ease(t / 300.0F);
        float headY = h * (0.12F + 0.80F * rise);
        float capR = h * (0.05F + 0.31F * ease((t - 8.0F) / 330.0F));
        float rc = capR * 0.40F;
        float rm = capR * 0.60F;
        float heatHead = 1.0F - ss(8.0F, 240.0F, t);
        float heatStem = 1.0F - ss(0.0F, 200.0F, t);
        float appear = ss(0.0F, 6.0F, t);

        // ---- pass 1: translucent smoke ----------------------------------------------------------
        VertexConsumer smoke = buffer.getBuffer(CloudRenderTypes.smoke());
        CloudGeo geo = new CloudGeo(smoke, ps.last(), 28);

        // stem
        float stemTop = Math.max(2.0F, headY - rc * 0.6F);
        CloudGeo.Rings stem = new CloudGeo.Rings(26);
        float sb = h * (0.095F + 0.04F * ease(t / 150.0F));
        float sm = h * 0.05F * (1.0F + 0.4F * ease(t / 300.0F));
        for (int i = 0; i < 26; i++) {
            float f = i / 25.0F;
            float r = sm + (sb - sm) * (float) Math.pow(1.0F - f, 2.4F)
                    + h * 0.006F * Mth.sin(f * 20.0F + t * 0.06F);
            stem.set(i, r, f * stemTop, h * 0.012F * Mth.sin(f * 5.0F + t * 0.015F), 0.0F,
                    heatStem * (0.25F + 0.75F * (1.0F - f)), 0.95F * fade * appear);
        }
        geo.lathe(stem, CloudGeo.SMOKE, diss, 0.0F, 2.0F);

        // rolling torus cap
        CloudGeo.Rings torus = new CloudGeo.Rings(23);
        for (int k = 0; k < 23; k++) {
            float th = (float) (Math.PI * 2.0 * k / 22.0);
            float under = 0.5F - 0.5F * Mth.sin(th);
            torus.set(k, rm + rc * Mth.cos(th), headY + 0.78F * rc * Mth.sin(th), 0.0F, 0.0F,
                    heatHead * (0.15F + 0.85F * under), 0.97F * fade * appear);
        }
        geo.lathe(torus, CloudGeo.SMOKE, diss, t * 0.012F, 2.0F);

        // dome that closes the torus
        CloudGeo.Rings dome = new CloudGeo.Rings(11);
        for (int k = 0; k < 11; k++) {
            float a = (float) (Math.PI / 2.0 * k / 10.0);
            dome.set(k, rm * Mth.cos(a), headY + 0.78F * rc + 0.32F * capR * Mth.sin(a), 0.0F, 0.0F,
                    heatHead * 0.25F, 0.97F * fade * appear);
        }
        geo.lathe(dome, CloudGeo.SMOKE, diss, t * 0.008F, 1.5F);

        // pyroclastic base surge / dust wall travelling with the blast front
        float surge = front + Math.max(0.0F, t - radius / (float) kind.wavefrontSpeed()) * 0.06F;
        float surgeFade = 1.0F - ss(180.0F, 330.0F, t);
        if (surgeFade > 0.0F) {
            CloudGeo.Rings wall = new CloudGeo.Rings(5);
            float wh = 0.045F * radius * (1.0F + 0.5F * s);
            wall.set(0, surge * 0.90F, 0.0F, 0.0F, 0.0F, 0.2F, 0.0F);
            wall.set(1, surge * 1.00F, wh * 0.45F, 0.0F, 0.0F, 0.25F, 0.85F * surgeFade);
            wall.set(2, surge * 0.97F, wh * 1.0F, 0.0F, 0.0F, 0.15F, 0.9F * surgeFade);
            wall.set(3, surge * 0.88F, wh * 1.3F, 0.0F, 0.0F, 0.1F, 0.7F * surgeFade);
            wall.set(4, surge * 0.70F, wh * 1.2F, 0.0F, 0.0F, 0.1F, 0.0F);
            geo.lathe(wall, CloudGeo.DUST, diss, t * 0.01F, 3.0F);
        }

        // ---- pass 2: additive fire and shockwaves ------------------------------------------------------
        VertexConsumer add = buffer.getBuffer(CloudRenderTypes.additive());
        CloudGeo fx = new CloudGeo(add, ps.last(), 32);
        if (t < 125.0F) {
            float rf = h * 0.23F * ease(t / 16.0F) * (1.0F - 0.32F * ss(48.0F, 150.0F, t));
            float cy = burstY + (headY - burstY) * ease(t / 120.0F) * 0.55F;
            CloudGeo.Rings ball = new CloudGeo.Rings(15);
            float a = 1.0F - ss(85.0F, 125.0F, t);
            float heat = 1.0F - 0.5F * ss(20.0F, 125.0F, t);
            for (int k = 0; k < 15; k++) {
                float an = (float) (Math.PI * k / 14.0);
                ball.set(k, rf * Mth.sin(an), cy - rf * Mth.cos(an), 0.0F, 0.0F, heat, a);
            }
            fx.lathe(ball, CloudGeo.FIRE, 0.0F, t * 0.02F, 2.0F);
        }
        if (t < 80.0F) {
            // expanding shock sphere
            float a = 0.30F * (1.0F - ss(0.0F, 80.0F, t));
            CloudGeo.Rings sphere = new CloudGeo.Rings(17);
            for (int k = 0; k < 17; k++) {
                float an = (float) (Math.PI * k / 16.0);
                sphere.set(k, front * Mth.sin(an), burstY - front * Mth.cos(an), 0.0F, 0.0F, 0.2F, a);
            }
            fx.lathe(sphere, CloudGeo.SHOCK, 0.0F, t * 0.03F, 2.0F);
        }
        if (t < 140.0F) {
            // bright ring racing along the ground
            float a = 0.9F * (1.0F - ss(40.0F, 140.0F, t));
            float w = Math.max(1.5F, 0.06F * radius);
            CloudGeo.Rings ring = new CloudGeo.Rings(4);
            ring.set(0, Math.max(0.0F, surge - w * 2.0F), 0.8F, 0.0F, 0.0F, 0.9F, 0.0F);
            ring.set(1, surge - w * 0.2F, 1.2F, 0.0F, 0.0F, 0.9F, a);
            ring.set(2, surge, 1.2F, 0.0F, 0.0F, 0.7F, a);
            ring.set(3, surge + w, 0.8F, 0.0F, 0.0F, 0.4F, 0.0F);
            fx.lathe(ring, CloudGeo.SHOCK, 0.0F, t * 0.02F, 1.0F);
        }
    }

    // ------------------------------------------------------------------ GBU-57 dust plume
    private void plume(BombType kind, float t, float radius, float front, PoseStack ps, MultiBufferSource buffer) {
        float fade = 1.0F - ss(125.0F, 190.0F, t);
        float diss = ss(95.0F, 190.0F, t);
        float hp = 25.0F * ease(t / 34.0F);
        float spread = ease(t / 48.0F);
        VertexConsumer smoke = buffer.getBuffer(CloudRenderTypes.smoke());
        CloudGeo geo = new CloudGeo(smoke, ps.last(), 24);

        CloudGeo.Rings col = new CloudGeo.Rings(22);
        for (int i = 0; i < 22; i++) {
            float f = i / 21.0F;
            float r = 2.2F + 5.5F * spread * (float) Math.pow(f, 0.8F)
                    + 0.55F * Mth.sin(f * 14.0F + t * 0.2F);
            col.set(i, r, f * hp, 1.2F * Mth.sin(f * 6.0F + t * 0.05F), 0.0F, (1.0F - ss(0.0F, 60.0F, t)) * (1.0F - f),
                    0.92F * fade * ss(0.0F, 4.0F, t));
        }
        geo.lathe(col, CloudGeo.DUST, diss, t * 0.02F, 2.0F);

        CloudGeo.Rings puff = new CloudGeo.Rings(13);
        float pr = 4.0F + 8.0F * spread;
        for (int k = 0; k < 13; k++) {
            float an = (float) (Math.PI * k / 12.0);
            puff.set(k, pr * Mth.sin(an), hp + 0.5F * pr - pr * 0.8F * Mth.cos(an), 0.0F, 0.0F, 0.0F,
                    0.85F * fade * ss(8.0F, 30.0F, t));
        }
        geo.lathe(puff, CloudGeo.DUST, diss, t * 0.015F, 2.0F);

        CloudGeo.Rings wall = new CloudGeo.Rings(4);
        float wr = Math.max(1.5F, front * 0.72F);
        float wf = 1.0F - ss(45.0F, 125.0F, t);
        wall.set(0, wr * 0.9F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        wall.set(1, wr, 2.0F, 0.0F, 0.0F, 0.0F, 0.85F * wf);
        wall.set(2, wr * 0.9F, 4.0F, 0.0F, 0.0F, 0.0F, 0.7F * wf);
        wall.set(3, wr * 0.7F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        geo.lathe(wall, CloudGeo.DUST, diss, t * 0.01F, 3.0F);

        VertexConsumer add = buffer.getBuffer(CloudRenderTypes.additive());
        CloudGeo fx = new CloudGeo(add, ps.last(), 28);
        if (t < 30.0F) {
            CloudGeo.Rings ring = new CloudGeo.Rings(4);
            float a = 0.8F * (1.0F - ss(0.0F, 30.0F, t));
            ring.set(0, Math.max(0.0F, front - 3.0F), 0.8F, 0.0F, 0.0F, 0.9F, 0.0F);
            ring.set(1, front - 0.5F, 1.1F, 0.0F, 0.0F, 0.9F, a);
            ring.set(2, front, 1.1F, 0.0F, 0.0F, 0.7F, a);
            ring.set(3, front + 2.0F, 0.8F, 0.0F, 0.0F, 0.4F, 0.0F);
            fx.lathe(ring, CloudGeo.SHOCK, 0.0F, t * 0.02F, 1.0F);
        }
    }
}
