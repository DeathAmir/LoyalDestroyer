package com.deathamir.loyaldestroyer.core;

import java.util.Arrays;

/** Pre-sorted offset lists so a blast can sweep outwards (nearest first) over several ticks. */
public final class BlastShape {
    public final int[] x;
    public final int[] y;
    public final int[] z;
    public final float[] dist;

    private BlastShape(int[] x, int[] y, int[] z, float[] dist) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.dist = dist;
    }

    public int size() {
        return dist.length;
    }

    /** Flat disc of columns (dy is always 0). */
    public static BlastShape disk(int radius) {
        int n = 0;
        int[] xs = new int[(2 * radius + 1) * (2 * radius + 1)];
        int[] zs = new int[xs.length];
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) {
                    xs[n] = dx;
                    zs[n] = dz;
                    n++;
                }
            }
        }
        return sorted(Arrays.copyOf(xs, n), new int[n], Arrays.copyOf(zs, n));
    }

    /** Full ball of block offsets. */
    public static BlastShape sphere(int radius) {
        int side = 2 * radius + 1;
        int[] xs = new int[side * side * side];
        int[] ys = new int[xs.length];
        int[] zs = new int[xs.length];
        int n = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                        xs[n] = dx;
                        ys[n] = dy;
                        zs[n] = dz;
                        n++;
                    }
                }
            }
        }
        return sorted(Arrays.copyOf(xs, n), Arrays.copyOf(ys, n), Arrays.copyOf(zs, n));
    }

    private static BlastShape sorted(int[] xs, int[] ys, int[] zs) {
        int n = xs.length;
        long[] keys = new long[n];
        for (int i = 0; i < n; i++) {
            double d = Math.sqrt((double) xs[i] * xs[i] + (double) ys[i] * ys[i] + (double) zs[i] * zs[i]);
            keys[i] = ((long) Math.round(d * 1000.0) << 32) | i;
        }
        Arrays.sort(keys);
        int[] ox = new int[n];
        int[] oy = new int[n];
        int[] oz = new int[n];
        float[] od = new float[n];
        for (int i = 0; i < n; i++) {
            int idx = (int) (keys[i] & 0xFFFFFFFFL);
            ox[i] = xs[idx];
            oy[i] = ys[idx];
            oz[i] = zs[idx];
            od[i] = (float) Math.sqrt((double) xs[idx] * xs[idx] + (double) ys[idx] * ys[idx]
                    + (double) zs[idx] * zs[idx]);
        }
        return new BlastShape(ox, oy, oz, od);
    }
}
