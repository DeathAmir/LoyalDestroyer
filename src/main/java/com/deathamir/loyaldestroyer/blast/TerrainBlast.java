package com.deathamir.loyaldestroyer.blast;

import com.deathamir.loyaldestroyer.LoyalConfig;
import com.deathamir.loyaldestroyer.core.BlastMath;
import com.deathamir.loyaldestroyer.core.BlastShape;
import com.deathamir.loyaldestroyer.core.BombType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Incremental terrain destruction. Nuclear bombs strip terrain column by column (budget falls with distance from the
 * burst point, hard blocks shield what lies below them); the penetrator carves a sphere underground. Work is spread
 * over many ticks following the expanding blast front.
 */
public final class TerrainBlast {
    private static final int FLAGS = 2 | 16 | 32;

    private final ServerLevel level;
    private final BombType kind;
    private final int cx;
    private final int cy;
    private final int cz;
    private final double radius;
    private final BlastShape shape;
    private final boolean spherical;
    private final RandomSource random;
    private int index;
    private int debris;

    public TerrainBlast(ServerLevel level, Vec3 centre, BombType kind, double radius) {
        this.level = level;
        this.kind = kind;
        this.cx = (int) Math.floor(centre.x);
        this.cy = (int) Math.floor(centre.y);
        this.cz = (int) Math.floor(centre.z);
        this.radius = radius;
        this.spherical = kind.penetrator();
        int r = (int) Math.ceil(radius);
        this.shape = spherical ? BlastShape.sphere(r) : BlastShape.disk(r);
        this.random = level.getRandom();
    }

    public boolean done() {
        return index >= shape.size();
    }

    public void advance(double front, int budget) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int ops = 0;
        while (index < shape.size() && shape.dist[index] <= front && ops < budget) {
            int i = index++;
            if (spherical) {
                ops += sphereBlock(pos, i);
            } else {
                ops += column(pos, i);
            }
        }
    }

    private int sphereBlock(BlockPos.MutableBlockPos pos, int i) {
        pos.set(cx + shape.x[i], cy + shape.y[i], cz + shape.z[i]);
        if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()
                || !level.hasChunkAt(pos)) {
            return 1;
        }
        BlockState st = level.getBlockState(pos);
        if (st.isAir()) {
            return 1;
        }
        float res = resistance(pos, st);
        double e = BlastMath.sphereEnergy(shape.dist[i], radius, kind.energy());
        if (res < BlastMath.Penetration.HARD_LIMIT && res < e) {
            if (debris < 280 && shape.dist[i] < radius * 0.62 && !st.hasBlockEntity()
                    && random.nextInt(18) == 0) {
                FallingBlockEntity fragment = FallingBlockEntity.fall(level, pos.immutable(), st);
                double dx = shape.x[i] + (random.nextDouble() - 0.5) * 2.0;
                double dz = shape.z[i] + (random.nextDouble() - 0.5) * 2.0;
                double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
                double kick = 0.45 + random.nextDouble() * 0.85;
                fragment.setDeltaMovement(dx / len * kick, 0.65 + random.nextDouble() * 1.45,
                        dz / len * kick);
                debris++;
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        }
        return 1;
    }

    private int column(BlockPos.MutableBlockPos pos, int i) {
        int x = cx + shape.x[i];
        int z = cz + shape.z[i];
        if (!level.hasChunkAt(x, z)) {
            return 1;
        }
        int minY = level.getMinBuildHeight();
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        if (top < minY) {
            return 1;
        }
        double h = shape.dist[i];
        double dy = cy - top;
        double budget = BlastMath.columnBudget(Math.sqrt(h * h + dy * dy), radius, kind.energy());
        if (budget <= 0) {
            return 1;
        }
        BlastMath.ColumnBudget cb = new BlastMath.ColumnBudget(budget, kind.depthCap(), 1000.0);
        int ops = 1;
        for (int y = top, scanned = 0; y >= minY && scanned < 96; y--, scanned++) {
            pos.set(x, y, z);
            BlockState st = level.getBlockState(pos);
            ops++;
            BlastMath.ColumnBudget.Action a = cb.next(resistance(pos, st), st.isAir(), !st.getFluidState().isEmpty());
            if (a == BlastMath.ColumnBudget.Action.STOP) {
                break;
            }
            if (a == BlastMath.ColumnBudget.Action.REMOVE) {
                remove(pos, st, h, x - cx, z - cz);
            }
        }
        return ops;
    }

    private float resistance(BlockPos pos, BlockState st) {
        if (st.isAir()) {
            return 0.0F;
        }
        if (st.getDestroySpeed(level, pos) < 0.0F) {
            return 3.6E6F;
        }
        return st.getBlock().getExplosionResistance();
    }

    private void remove(BlockPos.MutableBlockPos pos, BlockState st, double h, int dx, int dz) {
        if (LoyalConfig.DEBRIS.get() && debris < 260 && h > radius * 0.3 && !st.hasBlockEntity()
                && random.nextInt(220) == 0) {
            FallingBlockEntity e = FallingBlockEntity.fall(level, pos.immutable(), st);
            double len = Math.max(1.0, Math.sqrt((double) dx * dx + (double) dz * dz));
            double s = 0.5 + random.nextDouble() * 0.9;
            e.setDeltaMovement(dx / len * s, 0.8 + random.nextDouble() * 1.3, dz / len * s);
            debris++;
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
    }

    private static boolean isVegetation(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS)
                || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.VINE) || state.is(Blocks.SUGAR_CANE)
                || state.is(Blocks.BAMBOO) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(BlockTags.SAPLINGS);
    }

    /** Thermal pulse: removes vegetation, chars grass and ignites exposed flammable blocks. */
    public void scorch(int samples, double thermalRadius) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int n = 0; n < samples; n++) {
            double r = Math.sqrt(random.nextDouble()) * thermalRadius;
            double a = random.nextDouble() * Math.PI * 2.0;
            int x = cx + (int) (Math.cos(a) * r);
            int z = cz + (int) (Math.sin(a) * r);
            if (!level.hasChunkAt(x, z)) {
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            if (top < level.getMinBuildHeight()) {
                continue;
            }
            pos.set(x, top, z);
            BlockState st = level.getBlockState(pos);
            BlockPos above = pos.above();
            BlockState up = level.getBlockState(above);
            if (!up.isAir() && up.getFluidState().isEmpty() && up.canBeReplaced()) {
                level.setBlock(above, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            boolean removedVegetation = false;
            for (int y = top, depth = 0; y >= level.getMinBuildHeight() && depth < 32; y--, depth++) {
                pos.set(x, y, z);
                BlockState vegetation = level.getBlockState(pos);
                if (isVegetation(vegetation)) {
                    level.setBlock(pos, vegetation.is(Blocks.GRASS_BLOCK)
                            ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState(), FLAGS);
                    removedVegetation = true;
                }
            }
            pos.set(x, top, z);
            if (!removedVegetation && LoyalConfig.FIRE.get() && random.nextInt(6) == 0
                    && st.isFlammable(level, pos, Direction.UP) && level.getBlockState(above).isAir()) {
                level.setBlock(above, Blocks.FIRE.defaultBlockState(), 3);
            }
        }
    }
}
