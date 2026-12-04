package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.entity.BlastEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Screen flash and camera shake caused by detonations the local player can see / feel. */
public final class BlastClientEffects {
    private static final Map<Integer, BlastEntity> ACTIVE = new HashMap<>();
    private static final double SOUND_SPEED = 6.0;

    static void register(BlastEntity e) {
        ACTIVE.put(e.getId(), e);
    }

    /** 0..1 white-out intensity. */
    public static double flash(float partial) {
        Player p = Minecraft.getInstance().player;
        if (p == null) {
            return 0.0;
        }
        double best = 0.0;
        Vec3 eye = p.getEyePosition(partial);
        Iterator<BlastEntity> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            BlastEntity e = it.next();
            if (e.isRemoved()) {
                it.remove();
                continue;
            }
            BombType kind = e.getKind();
            double t = e.tickCount + partial;
            double curve = t < 4.0 ? t / 4.0 : Math.exp(-(t - 4.0) / 22.0);
            double base = kind.nuclear() ? 1.0 : 0.12;
            Vec3 to = e.position().subtract(eye);
            double d = Math.max(1.0, to.length());
            double distance = 1.0 / (1.0 + d / (e.radius() * 2.5));
            double facing = Math.max(0.0, p.getViewVector(partial).dot(to.scale(1.0 / d)));
            best = Math.max(best, base * curve * distance * (0.45 + 0.55 * facing) * 1.5);
        }
        return Math.min(1.0, best);
    }

    /** Camera shake amplitude in degrees. */
    public static double shake(float partial) {
        Player p = Minecraft.getInstance().player;
        if (p == null) {
            return 0.0;
        }
        double total = 0.0;
        for (BlastEntity e : ACTIVE.values()) {
            if (e.isRemoved()) {
                continue;
            }
            BombType kind = e.getKind();
            double t = e.tickCount + partial;
            double d = e.position().distanceTo(p.position());
            double r = e.radius();
            double front = Math.min(r, t * kind.wavefrontSpeed());
            double near = Math.max(0.0, 1.0 - Math.abs(d - front) / 14.0);
            double arrive = d / SOUND_SPEED;
            double rumble = t > arrive ? 0.7 * Math.exp(-(t - arrive) / 45.0) : 0.0;
            double scale = (kind.nuclear() ? 1.0 : 0.5) / (1.0 + d / (r * 2.0));
            total += (near * 4.0 + rumble) * scale;
        }
        return Math.min(6.0, total);
    }

    private BlastClientEffects() {
    }
}
