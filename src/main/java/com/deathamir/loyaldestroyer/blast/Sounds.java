package com.deathamir.loyaldestroyer.blast;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Looks vanilla sounds up by id so we do not depend on field types that changed between versions. */
public final class Sounds {
    public static SoundEvent get(String id) {
        return BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.withDefaultNamespace(id));
    }

    public static void play(Level level, double x, double y, double z, String id, float volume, float pitch) {
        SoundEvent e = get(id);
        if (e != null) {
            level.playSound(null, x, y, z, e, SoundSource.AMBIENT, volume, pitch);
        }
    }

    private Sounds() {
    }
}
