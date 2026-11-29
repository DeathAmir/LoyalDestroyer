package com.deathamir.loyaldestroyer.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class ObjMesh {
    private final float[] vertices;

    private ObjMesh(float[] vertices) {
        this.vertices = vertices;
    }

    public static ObjMesh load(ResourceLocation location, boolean flipV) {
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        List<FaceVertex[]> triangles = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Minecraft.getInstance().getResourceManager().open(location), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                String[] parts = trimmed.split("\\s+");
                switch (parts[0]) {
                    case "v" -> {
                        if (parts.length >= 4) {
                            positions.add(new float[]{
                                    Float.parseFloat(parts[1]),
                                    Float.parseFloat(parts[2]),
                                    Float.parseFloat(parts[3])
                            });
                        }
                    }
                    case "vt" -> {
                        if (parts.length >= 3) {
                            uvs.add(new float[]{
                                    Float.parseFloat(parts[1]),
                                    Float.parseFloat(parts[2])
                            });
                        }
                    }
                    case "vn" -> {
                        if (parts.length >= 4) {
                            normals.add(new float[]{
                                    Float.parseFloat(parts[1]),
                                    Float.parseFloat(parts[2]),
                                    Float.parseFloat(parts[3])
                            });
                        }
                    }
                    case "f" -> {
                        if (parts.length < 4) {
                            continue;
                        }
                        FaceVertex[] polygon = new FaceVertex[parts.length - 1];
                        for (int i = 1; i < parts.length; i++) {
                            String[] indices = parts[i].split("/", -1);
                            int positionIndex = resolveIndex(indices[0], positions.size());
                            int uvIndex = indices.length > 1 && !indices[1].isEmpty()
                                    ? resolveIndex(indices[1], uvs.size()) : -1;
                            int normalIndex = indices.length > 2 && !indices[2].isEmpty()
                                    ? resolveIndex(indices[2], normals.size()) : -1;
                            polygon[i - 1] = new FaceVertex(positionIndex, uvIndex, normalIndex);
                        }
                        for (int i = 1; i < polygon.length - 1; i++) {
                            triangles.add(new FaceVertex[]{polygon[0], polygon[i], polygon[i + 1]});
                        }
                    }
                    default -> {
                    }
                }
            }
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Unable to load OBJ model " + location, exception);
        }

        if (positions.isEmpty() || triangles.isEmpty()) {
            throw new IllegalStateException("OBJ model has no renderable geometry: " + location);
        }

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;

        for (float[] position : positions) {
            minX = Math.min(minX, position[0]);
            minY = Math.min(minY, position[1]);
            minZ = Math.min(minZ, position[2]);
            maxX = Math.max(maxX, position[0]);
            maxY = Math.max(maxY, position[1]);
            maxZ = Math.max(maxZ, position[2]);
        }

        float centerX = (minX + maxX) * 0.5F;
        float centerY = (minY + maxY) * 0.5F;
        float centerZ = (minZ + maxZ) * 0.5F;
        List<Float> output = new ArrayList<>(triangles.size() * 3 * 8);

        for (FaceVertex[] triangle : triangles) {
            float[] p0 = positions.get(triangle[0].position());
            float[] p1 = positions.get(triangle[1].position());
            float[] p2 = positions.get(triangle[2].position());
            float[] faceNormal = calculateNormal(p0, p1, p2);

            for (FaceVertex vertex : triangle) {
                float[] position = positions.get(vertex.position());
                float[] uv = vertex.uv() >= 0 ? uvs.get(vertex.uv()) : new float[]{0.0F, 0.0F};
                float[] normal = vertex.normal() >= 0 ? normals.get(vertex.normal()) : faceNormal;

                output.add(position[0] - centerX);
                output.add(position[1] - centerY);
                output.add(position[2] - centerZ);
                output.add(uv[0]);
                output.add(flipV ? 1.0F - uv[1] : uv[1]);
                output.add(normal[0]);
                output.add(normal[1]);
                output.add(normal[2]);
            }
        }

        float[] data = new float[output.size()];
        for (int i = 0; i < output.size(); i++) {
            data[i] = output.get(i);
        }
        return new ObjMesh(data);
    }

    public void render(PoseStack.Pose pose, VertexConsumer consumer, int packedLight) {
        for (int i = 0; i < vertices.length; i += 8) {
            consumer.addVertex(pose, vertices[i], vertices[i + 1], vertices[i + 2])
                    .setColor(255, 255, 255, 255)
                    .setUv(vertices[i + 3], vertices[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(packedLight)
                    .setNormal(pose, vertices[i + 5], vertices[i + 6], vertices[i + 7]);
        }
    }

    private static int resolveIndex(String value, int size) {
        int index = Integer.parseInt(value);
        return index > 0 ? index - 1 : size + index;
    }

    private static float[] calculateNormal(float[] a, float[] b, float[] c) {
        float abX = b[0] - a[0];
        float abY = b[1] - a[1];
        float abZ = b[2] - a[2];
        float acX = c[0] - a[0];
        float acY = c[1] - a[1];
        float acZ = c[2] - a[2];
        float x = abY * acZ - abZ * acY;
        float y = abZ * acX - abX * acZ;
        float z = abX * acY - abY * acX;
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        if (length < 1.0E-6F) {
            return new float[]{0.0F, 1.0F, 0.0F};
        }
        return new float[]{x / length, y / length, z / length};
    }

    private record FaceVertex(int position, int uv, int normal) {
    }
}
