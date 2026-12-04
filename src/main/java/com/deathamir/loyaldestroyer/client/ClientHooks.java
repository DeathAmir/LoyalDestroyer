package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.blast.Sounds;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.entity.BlastEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Entry points called from common entity code on the logical client (keeps client classes out of the server). */
public final class ClientHooks {
    private static final double SOUND_SPEED = 6.0;

    public static void blastTick(BlastEntity e) {
        BlastClientEffects.register(e);
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.level == null || e.clientSoundPlayed) {
            return;
        }
        double d = p.position().distanceTo(e.position());
        if (e.tickCount < d / SOUND_SPEED) {
            return;
        }
        e.clientSoundPlayed = true;
        BombType kind = e.getKind();
        float vol = (float) Math.min(40.0, 8.0 + e.radius() / 4.0);
        if (kind.nuclear()) {
            play(mc, e, "entity.generic.explode", vol, 0.45F);
            play(mc, e, "entity.generic.explode", vol * 0.8F, 0.3F);
            play(mc, e, "entity.lightning_bolt.thunder", vol, 0.5F);
            play(mc, e, "entity.wither.break_block", vol * 0.6F, 0.4F);
        } else {
            play(mc, e, "entity.generic.explode", vol, 0.6F);
            play(mc, e, "block.anvil.land", vol * 0.5F, 0.4F);
            play(mc, e, "entity.lightning_bolt.thunder", vol * 0.5F, 0.7F);
        }
    }

    private static void play(Minecraft mc, BlastEntity e, String id, float volume, float pitch) {
        SoundEvent sound = Sounds.get(id);
        if (sound != null) {
            mc.level.playLocalSound(e.getX(), e.getY(), e.getZ(), sound, SoundSource.AMBIENT, volume, pitch, false);
        }
    }

    private ClientHooks() {
    }
}
