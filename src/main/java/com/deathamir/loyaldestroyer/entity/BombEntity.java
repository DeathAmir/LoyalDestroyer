package com.deathamir.loyaldestroyer.entity;

import com.deathamir.loyaldestroyer.LoyalConfig;
import com.deathamir.loyaldestroyer.blast.Sounds;
import com.deathamir.loyaldestroyer.core.BlastMath;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.entity.WaterSplashEntity;
import com.deathamir.loyaldestroyer.event.TargetEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/** A released bomb: falls nose-first, airbursts (nuclear) or burrows into the ground (GBU-57 MOP). */
public class BombEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHUTE =
            SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GUIDED =
            SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> TARGET_X =
            SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y =
            SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z =
            SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.FLOAT);

    private static final double GRAVITY = 0.05;
    private static final double MAX_SPEED = 6.0;
    private static final int ARM_TICKS = 30;

    private enum State { FALLING, PENETRATING, FUSE }

    private State state = State.FALLING;
    private int fuse;
    private int age;
    private BlastMath.Penetration penetration;
    private Vec3 burrowDir = new Vec3(0, -1, 0);
    private UUID targetMarkerId;

    public BombEntity(EntityType<? extends BombEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setTargetMarker(UUID markerId) {
        targetMarkerId = markerId;
    }

    public void setKind(BombType kind) {
        entityData.set(KIND, kind.ordinal());
    }

    public BombType getKind() {
        return BombType.byOrdinal(entityData.get(KIND));
    }

    public boolean hasChute() {
        return entityData.get(CHUTE);
    }

    public void setGuidanceTarget(Vec3 target) {
        entityData.set(TARGET_X, (float) target.x);
        entityData.set(TARGET_Y, (float) target.y);
        entityData.set(TARGET_Z, (float) target.z);
        entityData.set(GUIDED, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(CHUTE, false);
        builder.define(GUIDED, false);
        builder.define(TARGET_X, 0.0F);
        builder.define(TARGET_Y, 0.0F);
        builder.define(TARGET_Z, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (level().isClientSide || !(level() instanceof ServerLevel sl)) {
            return;
        }
        switch (state) {
            case FALLING -> fall(sl);
            case PENETRATING -> burrow(sl);
            case FUSE -> {
                if (--fuse <= 0) {
                    detonate(sl, position());
                }
            }
        }
    }

    private void fall(ServerLevel sl) {
        BombType kind = getKind();
        Vec3 v = getDeltaMovement();
        if (kind.hasParachute() && age > 25) {
            entityData.set(CHUTE, true);
        }
        if (hasChute()) {
            double chuteDescent = kind == BombType.TSAR_BOMBA ? -0.75 : -0.45;
            v = new Vec3(v.x * 0.96, v.y + (chuteDescent - v.y) * 0.12, v.z * 0.96);
        } else {
            v = v.add(0.0, -GRAVITY, 0.0).scale(0.997);
            if (v.length() > MAX_SPEED) {
                v = v.scale(MAX_SPEED / v.length());
            }
        }
        if (entityData.get(GUIDED)) {
            Vec3 target = new Vec3(entityData.get(TARGET_X), entityData.get(TARGET_Y), entityData.get(TARGET_Z));
            Vec3 toTarget = target.subtract(position());
            if (toTarget.length() <= Math.max(4.0, v.length())) {
                impact(sl, target, v);
                return;
            }
            if (toTarget.lengthSqr() > 1.0) {
                double guidedSpeed = Math.max(5.0, Math.min(8.0, Math.max(v.length(), 5.0)));
                Vec3 desired = toTarget.normalize().scale(guidedSpeed);
                v = v.lerp(desired, 0.62);
                if (v.length() > 8.0) v = v.scale(8.0 / v.length());
            }
        }
        setDeltaMovement(v);
        Vec3 from = position();
        Vec3 to = from.add(v);
        orient(v);
        if (to.y < sl.getMinBuildHeight() - 64) {
            discard();
            return;
        }
        BlockHitResult hit = sl.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, this));
        if (hit.getType() != HitResult.Type.MISS) {
            impact(sl, hit.getLocation(), v);
            return;
        }
        setPos(to.x, to.y, to.z);
        if (kind.nuclear() && age > ARM_TICKS && !entityData.get(GUIDED)) {
            BlockPos bp = blockPosition();
            int ground = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
            boolean waterSurface = !sl.getFluidState(new BlockPos(bp.getX(), ground - 1, bp.getZ())).isEmpty();
            double burst = kind.burstHeight() * LoyalConfig.BLAST_SCALE.get();
            if (!waterSurface && getY() - ground <= burst) {
                detonate(sl, position());
            }
        }
    }

    private void impact(ServerLevel sl, Vec3 where, Vec3 velocity) {
        BombType kind = getKind();
        BlockPos impactPos = BlockPos.containing(where);
        boolean waterImpact = !sl.getFluidState(impactPos).isEmpty()
                || !sl.getFluidState(impactPos.below()).isEmpty();
        if (waterImpact) {
            WaterSplashEntity splash = ModEntities.WATER_SPLASH.get().create(sl);
            if (splash != null) {
                splash.setPos(where.x, where.y, where.z);
                sl.addFreshEntity(splash);
            }
            sl.sendParticles(ParticleTypes.SPLASH, where.x, where.y, where.z, 150, 2.8, 1.5, 2.8, 0.42);
            sl.sendParticles(ParticleTypes.BUBBLE, where.x, where.y, where.z, 90, 1.8, 2.2, 1.8, 0.18);
        }
        if (kind.nuclear()) {
            detonate(sl, where.add(0.0, 1.0, 0.0));
            return;
        }
        setPos(where.x, where.y, where.z);
        if (!waterImpact) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                    where.x, where.y + 0.5, where.z, 26, 0.55, 0.45, 0.55, 0.18);
        }
        burrowDir = velocity.length() > 1.0E-4 ? velocity.normalize() : new Vec3(0, -1, 0);
        penetration = new BlastMath.Penetration(velocity.length());
        state = State.PENETRATING;
        setDeltaMovement(Vec3.ZERO);
        Sounds.play(sl, where.x, where.y, where.z, "block.anvil.land", 2.0F, 0.5F);
    }

    private void burrow(ServerLevel sl) {
        for (int i = 0; i < 3; i++) {
            Vec3 next = position().add(burrowDir);
            BlockPos bp = BlockPos.containing(next);
            if (!sl.hasChunkAt(bp)) {
                startFuse();
                return;
            }
            BlockState st = sl.getBlockState(bp);
            double res = resistance(sl, bp, st);
            BlastMath.Penetration.Result r = penetration.step(res);
            if (r == BlastMath.Penetration.Result.STOP_HARD) {
                startFuse();
                return;
            }
            carve(sl, next);
            setPos(next.x, next.y, next.z);
            if (r != BlastMath.Penetration.Result.CONTINUE) {
                startFuse();
                return;
            }
        }
        if (age % 2 == 0) {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 2, 0.3, 0.3, 0.3, 0.02);
        }
    }

    private static double resistance(ServerLevel sl, BlockPos bp, BlockState st) {
        if (st.isAir() || !st.getFluidState().isEmpty()) {
            return 0.0;
        }
        if (st.getDestroySpeed(sl, bp) < 0.0F) {
            return 3.6E6;
        }
        return st.getBlock().getExplosionResistance();
    }

    private void carve(ServerLevel sl, Vec3 centre) {
        if (!LoyalConfig.TERRAIN_DAMAGE.get()) {
            return;
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 2) {
                        continue;
                    }
                    m.set(Mth.floor(centre.x) + dx, Mth.floor(centre.y) + dy, Mth.floor(centre.z) + dz);
                    BlockState st = sl.getBlockState(m);
                    if (!st.isAir() && st.getFluidState().isEmpty()
                            && resistance(sl, m, st) < BlastMath.Penetration.HARD_LIMIT) {
                        sl.setBlock(m, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                    }
                }
            }
        }
    }

    private void startFuse() {
        state = State.FUSE;
        fuse = 8;
    }

    private void orient(Vec3 v) {
        if (v.lengthSqr() < 1.0E-6) {
            return;
        }
        setYRot((float) (Mth.atan2(-v.x, v.z) * 57.29577951308232));
        setXRot((float) (Mth.atan2(-v.y, v.horizontalDistance()) * 57.29577951308232));
    }

    private void detonate(ServerLevel sl, Vec3 at) {
        BlastEntity blast = ModEntities.BLAST.get().create(sl);
        if (blast != null) {
            blast.setKind(getKind());
            blast.setPos(at.x, at.y, at.z);
            sl.addFreshEntity(blast);
        }
        if (targetMarkerId != null) {
            TargetEvents.onTargetBombDetonated(sl, targetMarkerId);
            targetMarkerId = null;
        }
        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getInt("Kind"));
        age = tag.getInt("Age");
        targetMarkerId = tag.hasUUID("TargetMarker") ? tag.getUUID("TargetMarker") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", entityData.get(KIND));
        tag.putInt("Age", age);
        if (targetMarkerId != null) tag.putUUID("TargetMarker", targetMarkerId);
    }
}
