package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Lazy cache of the generated OBJ models; cleared on resource reload. */
public final class ObjModels {
    private static final Map<String, ObjModel> CACHE = new HashMap<>();

    public static ObjModel get(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID,
                    "models/obj/" + n + ".obj");
            try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(rl).open()) {
                return ObjModel.parse(in);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot load " + rl, e);
            }
        });
    }

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(LoyalDestroyer.MOD_ID, "textures/entity/" + name + ".png");
    }

    public static void clear() {
        CACHE.clear();
    }

    private ObjModels() {
    }
}
