package com.deathamir.loyaldestroyer;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class LoyalConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue BLAST_SCALE;
    public static final ModConfigSpec.IntValue BLOCKS_PER_TICK;
    public static final ModConfigSpec.BooleanValue TERRAIN_DAMAGE;
    public static final ModConfigSpec.BooleanValue ENTITY_DAMAGE;
    public static final ModConfigSpec.BooleanValue FIRE;
    public static final ModConfigSpec.BooleanValue DEBRIS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("blast");
        BLAST_SCALE = b.comment("Multiplier for every blast radius (and burst height).")
                .defineInRange("blastScale", 1.0, 0.25, 4.0);
        BLOCKS_PER_TICK = b.comment("Maximum block checks per tick while a blast expands (lower = less lag).")
                .defineInRange("blocksPerTick", 40000, 2000, 400000);
        TERRAIN_DAMAGE = b.comment("Bombs destroy blocks.").define("terrainDamage", true);
        ENTITY_DAMAGE = b.comment("Bombs hurt entities (thermal pulse + blast wave).").define("entityDamage", true);
        FIRE = b.comment("The thermal pulse sets trees and buildings on fire.").define("fire", true);
        DEBRIS = b.comment("Launch falling-block debris out of craters.").define("debris", true);
        b.pop();
        SPEC = b.build();
    }

    private LoyalConfig() {
    }
}
