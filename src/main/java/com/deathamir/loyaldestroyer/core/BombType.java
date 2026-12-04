package com.deathamir.loyaldestroyer.core;

/** The four bombs of the mod. Pure data - no Minecraft classes so it can be unit tested. */
public enum BombType {
    //          id            length diam  nuclear radius burst energy depth speed cloud chute
    LITTLE_BOY("little_boy", 3.00, 0.71, true, 100, 38, 4200, 42, 1.45, 1.12, false),
    FAT_MAN("fat_man", 3.25, 1.52, true, 120, 44, 6000, 52, 1.65, 1.42, false),
    TSAR_BOMBA("tsar_bomba", 8.00, 2.10, true, 190, 120, 900, 48, 2.7, 3.15, true),
    GBU_57_MOP("gbu_57_mop", 6.20, 0.80, false, 34, 0, 60, 0, 1.0, 0.00, false);

    private final String id;
    private final double length;
    private final double diameter;
    private final boolean nuclear;
    private final int blastRadius;
    private final int burstHeight;
    private final double energy;
    private final int depthCap;
    private final double wavefrontSpeed;
    private final double cloudScale;
    private final boolean parachute;

    BombType(String id, double length, double diameter, boolean nuclear, int blastRadius, int burstHeight,
             double energy, int depthCap, double wavefrontSpeed, double cloudScale, boolean parachute) {
        this.id = id;
        this.length = length;
        this.diameter = diameter;
        this.nuclear = nuclear;
        this.blastRadius = blastRadius;
        this.burstHeight = burstHeight;
        this.energy = energy;
        this.depthCap = depthCap;
        this.wavefrontSpeed = wavefrontSpeed;
        this.cloudScale = cloudScale;
        this.parachute = parachute;
    }

    public String id() { return id; }
    public double length() { return length; }
    public double diameter() { return diameter; }
    public boolean nuclear() { return nuclear; }
    /** Blast radius in blocks (before the config scale is applied). */
    public int blastRadius() { return blastRadius; }
    /** Preferred air-burst height above the terrain (0 for the penetrator). */
    public int burstHeight() { return burstHeight; }
    /** Energy budget in "block resistance" units at ground zero. */
    public double energy() { return energy; }
    public int depthCap() { return depthCap; }
    /** Blocks per tick the blast front expands. */
    public double wavefrontSpeed() { return wavefrontSpeed; }
    public double cloudScale() { return cloudScale; }
    public boolean hasParachute() { return parachute; }
    public boolean penetrator() { return !nuclear; }

    public String translationKey() { return "item.loyaldestroyer." + id; }

    public static BombType byOrdinal(int ordinal) {
        BombType[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, ordinal))];
    }
}
