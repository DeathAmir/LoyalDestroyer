package com.deathamir.loyaldestroyer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Minimal OBJ loader (triangulated groups with v/vt/vn) that renders straight into a VertexConsumer. */
public final class ObjModel {
    /** 8 floats per vertex (x y z u v nx ny nz), 3 vertices per triangle. */
    public static final class Group {
        public final String name;
        public final float[] data;

        Group(String name, float[] data) {
            this.name = name;
            this.data = data;
        }

        public int triangles() {
            return data.length / 24;
        }
    }

    private final Map<String, Group> groups = new LinkedHashMap<>();

    public Group group(String name) {
        return groups.get(name);
    }

    public Map<String, Group> groups() {
        return groups;
    }

    /** Centre of the bounding box of every group accepted by the filter. */
    public float[] centre(Predicate<String> filter) {
        float[] mn = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] mx = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (Group g : groups.values()) {
            if (!filter.test(g.name)) {
                continue;
            }
            for (int i = 0; i < g.data.length; i += 8) {
                for (int k = 0; k < 3; k++) {
                    mn[k] = Math.min(mn[k], g.data[i + k]);
                    mx[k] = Math.max(mx[k], g.data[i + k]);
                }
            }
        }
        return new float[]{(mn[0] + mx[0]) / 2, (mn[1] + mx[1]) / 2, (mn[2] + mx[2]) / 2,
                mx[0] - mn[0], mx[1] - mn[1], mx[2] - mn[2]};
    }

    public static ObjModel parse(InputStream in) throws IOException {
        List<float[]> v = new ArrayList<>();
        List<float[]> vt = new ArrayList<>();
        List<float[]> vn = new ArrayList<>();
        Map<String, List<Float>> out = new LinkedHashMap<>();
        List<Float> cur = null;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] p = line.trim().split("\\s+");
                switch (p[0]) {
                    case "o", "g" -> cur = out.computeIfAbsent(p[1], k -> new ArrayList<>());
                    case "v" -> v.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]),
                            Float.parseFloat(p[3])});
                    case "vt" -> vt.add(new float[]{Float.parseFloat(p[1]), 1.0F - Float.parseFloat(p[2])});
                    case "vn" -> vn.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]),
                            Float.parseFloat(p[3])});
                    case "f" -> {
                        if (cur == null) {
                            cur = out.computeIfAbsent("default", k -> new ArrayList<>());
                        }
                        for (int i = 2; i < p.length - 1; i++) {
                            emit(cur, v, vt, vn, p[1]);
                            emit(cur, v, vt, vn, p[i]);
                            emit(cur, v, vt, vn, p[i + 1]);
                        }
                    }
                    default -> {
                    }
                }
            }
        }
        ObjModel model = new ObjModel();
        for (Map.Entry<String, List<Float>> e : out.entrySet()) {
            float[] data = new float[e.getValue().size()];
            for (int i = 0; i < data.length; i++) {
                data[i] = e.getValue().get(i);
            }
            model.groups.put(e.getKey(), new Group(e.getKey(), data));
        }
        return model;
    }

    private static void emit(List<Float> out, List<float[]> v, List<float[]> vt, List<float[]> vn, String token) {
        String[] t = token.split("/");
        float[] pos = v.get(Integer.parseInt(t[0]) - 1);
        float[] uv = t.length > 1 && !t[1].isEmpty() ? vt.get(Integer.parseInt(t[1]) - 1) : new float[]{0, 0};
        float[] n = t.length > 2 ? vn.get(Integer.parseInt(t[2]) - 1) : new float[]{0, 1, 0};
        for (float f : pos) {
            out.add(f);
        }
        out.add(uv[0]);
        out.add(uv[1]);
        for (float f : n) {
            out.add(f);
        }
    }

    public static void render(Group g, PoseStack.Pose pose, VertexConsumer vc, int light, int overlay,
                              int r, int gr, int b, int a) {
        float[] d = g.data;
        for (int tri = 0; tri < d.length; tri += 24) {
            // triangle -> degenerate quad (a, b, c, c)
            vertex(vc, pose, d, tri, light, overlay, r, gr, b, a);
            vertex(vc, pose, d, tri + 8, light, overlay, r, gr, b, a);
            vertex(vc, pose, d, tri + 16, light, overlay, r, gr, b, a);
            vertex(vc, pose, d, tri + 16, light, overlay, r, gr, b, a);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float[] d, int o, int light, int overlay,
                               int r, int g, int b, int a) {
        vc.addVertex(pose, d[o], d[o + 1], d[o + 2])
                .setColor(r, g, b, a)
                .setUv(d[o + 3], d[o + 4])
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, d[o + 5], d[o + 6], d[o + 7]);
    }
}
