package com.deathamir.loyaldestroyer.core;

/** Formulas shared by the server logic and the unit tests. */
public final class BlastMath {
    private BlastMath() {
    }

    /** Resistance budget available to a terrain column that lies d3 blocks from the burst point. */
    public static double columnBudget(double d3, double radius, double energy) {
        if (d3 >= radius || radius <= 0) {
            return 0.0;
        }
        return energy * Math.pow(1.0 - d3 / radius, 1.4);
    }

    /** Energy available to a spherical (underground) blast at distance d. */
    public static double sphereEnergy(double d, double radius, double energy) {
        if (d >= radius || radius <= 0) {
            return 0.0;
        }
        return energy * (1.0 - d / radius);
    }

    public static double front(int tick, double speed, double radius) {
        return Math.min(radius, tick * speed);
    }

    public static double thermalRadius(double radius) {
        return radius * 1.9;
    }

    /** Blast-wave damage against an entity d blocks away (20 = 10 hearts). */
    public static float blastDamage(double d, double radius, double fireballRadius) {
        if (d >= radius) {
            return 0f;
        }
        if (d <= fireballRadius) {
            return 1000f;
        }
        double t = 1.0 - (d - fireballRadius) / (radius - fireballRadius);
        return (float) (60.0 * t * t);
    }

    public static float thermalDamage(double d, double thermalRadius) {
        if (d >= thermalRadius) {
            return 0f;
        }
        double t = 1.0 - d / thermalRadius;
        return (float) (24.0 * t * t);
    }

    /** How a terrain column is consumed by a blast, top to bottom. */
    public static final class ColumnBudget {
        public enum Action { SKIP, REMOVE, STOP }

        private double budget;
        private int removed;
        private final int depthCap;
        private final double hardLimit;

        public ColumnBudget(double budget, int depthCap, double hardLimit) {
            this.budget = budget;
            this.depthCap = depthCap;
            this.hardLimit = hardLimit;
        }

        public Action next(float resistance, boolean air, boolean fluid) {
            if (budget <= 0 || removed >= depthCap) {
                return Action.STOP;
            }
            if (air) {
                return Action.SKIP;
            }
            if (fluid) {
                budget -= 2.0;
                return Action.SKIP;
            }
            if (resistance >= hardLimit) {
                return Action.STOP;
            }
            budget -= Math.max(0.4, resistance);
            removed++;
            return Action.REMOVE;
        }

        public int removed() { return removed; }
    }

    /** Bunker-buster: burrows through blocks until energy, depth or a hard block stops it. */
    public static final class Penetration {
        public static final double HARD_LIMIT = 1000.0;
        public static final int MAX_DEPTH = 70;

        public enum Result { CONTINUE, STOP_HARD, STOP_ENERGY, STOP_DEPTH }

        private double energy;
        private int depth;

        public Penetration(double impactSpeed) {
            this.energy = 520.0 + 60.0 * impactSpeed;
        }

        public Result step(double resistance) {
            if (resistance >= HARD_LIMIT) {
                return Result.STOP_HARD;
            }
            energy -= 1.0 + Math.max(0.0, resistance);
            if (energy <= 0) {
                return Result.STOP_ENERGY;
            }
            depth++;
            return depth >= MAX_DEPTH ? Result.STOP_DEPTH : Result.CONTINUE;
        }

        public int depth() { return depth; }
        public double energy() { return energy; }
    }
}
