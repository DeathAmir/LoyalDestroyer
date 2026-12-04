package com.deathamir.loyaldestroyer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Builds surfaces of revolution (stem, torus cap, domes, spheres, rings) for the cloud shader. */
final class CloudGeo {
    static final int SMOKE = 0;
    static final int FIRE = 120;
    static final int SHOCK = 190;
    static final int WATER = 225;
    static final int DUST = 255;

    private static final int FULL_LIGHT = 15728880;

    private final VertexConsumer vc;
    private final PoseStack.Pose pose;
    private final int segs;
    private final float[] cos;
    private final float[] sin;
    private final float[] ang;

    CloudGeo(VertexConsumer vc, PoseStack.Pose pose, int segs) {
        this.vc = vc;
        this.pose = pose;
        this.segs = segs;
        this.cos = new float[segs + 1];
        this.sin = new float[segs + 1];
        this.ang = new float[segs + 1];
        for (int j = 0; j <= segs; j++) {
            ang[j] = (float) (Math.PI * 2.0 * j / segs);
            cos[j] = Mth.cos(ang[j]);
            sin[j] = Mth.sin(ang[j]);
        }
    }

    /** One ring of a surface of revolution. */
    static final class Rings {
        final int n;
        final float[] r;
        final float[] y;
        final float[] cx;
        final float[] cz;
        final float[] heat;
        final float[] alpha;

        Rings(int n) {
            this.n = n;
            r = new float[n];
            y = new float[n];
            cx = new float[n];
            cz = new float[n];
            heat = new float[n];
            alpha = new float[n];
        }

        void set(int i, float radius, float height, float offX, float offZ, float h, float a) {
            r[i] = radius;
            y[i] = height;
            cx[i] = offX;
            cz[i] = offZ;
            heat[i] = h;
            alpha[i] = a;
        }
    }

    void lathe(Rings g, int mode, float dissolve, float vScroll, float vScale) {
        float[] nr = new float[g.n];
        float[] ny = new float[g.n];
        for (int i = 0; i < g.n; i++) {
            int a = Math.max(i - 1, 0);
            int b = Math.min(i + 1, g.n - 1);
            float dr = g.r[b] - g.r[a];
            float dy = g.y[b] - g.y[a];
            float len = Mth.sqrt(dr * dr + dy * dy);
            if (len < 1.0E-6F) {
                nr[i] = 0.0F;
                ny[i] = 1.0F;
            } else {
                nr[i] = dy / len;
                ny[i] = -dr / len;
            }
        }
        int diss = Mth.clamp((int) (dissolve * 255.0F), 0, 255);
        for (int i = 0; i < g.n - 1; i++) {
            if (g.alpha[i] <= 0.003F && g.alpha[i + 1] <= 0.003F) {
                continue;
            }
            float v0 = vScale * i / (g.n - 1) + vScroll;
            float v1 = vScale * (i + 1) / (g.n - 1) + vScroll;
            for (int j = 0; j < segs; j++) {
                vertex(g, nr, ny, i, j, v0, mode, diss);
                vertex(g, nr, ny, i, j + 1, v0, mode, diss);
                vertex(g, nr, ny, i + 1, j + 1, v1, mode, diss);
                vertex(g, nr, ny, i + 1, j, v1, mode, diss);
            }
        }
    }

    private void vertex(Rings g, float[] nr, float[] ny, int i, int j, float v, int mode, int diss) {
        float x = g.cx[i] + g.r[i] * cos[j];
        float z = g.cz[i] + g.r[i] * sin[j];
        vc.addVertex(pose, x, g.y[i], z)
                .setColor(Mth.clamp((int) (g.heat[i] * 255.0F), 0, 255), mode, diss,
                        Mth.clamp((int) (g.alpha[i] * 255.0F), 0, 255))
                .setUv(ang[j], v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_LIGHT)
                .setNormal(pose, nr[i] * cos[j], ny[i], nr[i] * sin[j]);
    }
}
