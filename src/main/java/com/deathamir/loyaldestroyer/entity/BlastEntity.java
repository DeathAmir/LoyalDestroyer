package com.deathamir.loyaldestroyer.entity;

import com.deathamir.loyaldestroyer.LoyalConfig;
import com.deathamir.loyaldestroyer.blast.TerrainBlast;
import com.deathamir.loyaldestroyer.client.ClientHooks;
import com.deathamir.loyaldestroyer.core.BlastMath;
import com.deathamir.loyaldestroyer.core.BombType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Controller of one detonation. On the server it expands the blast front (terrain, entities, fire); on the client
 * it is rendered as the mushroom cloud / dust plume and drives the flash, shake and delayed thunder.
 */
public class BlastEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(BlastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BASE_Y =
            SynchedEntityData.defineId(BlastEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(BlastEntity.class, EntityDataSerializers.FLOAT);

    /** Client only: the delayed thunder has been played. */
    public boolean clientSoundPlayed;
    private TerrainBlast terrain;
    private boolean started;
    private double prevFront;

    public BlastEntity(EntityType<? extends BlastEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setKind(BombType kind) {
        entityData.set(KIND, kind.ordinal());
        entityData.set(SCALE, LoyalConfig.BLAST_SCALE.get().floatValue());
    }

    public BombType getKind() { return BombType.byOrdinal(entityData.get(KIND)); }
    public float getBaseY() { return entityData.get(BASE_Y); }
    public float getScale() { return entityData.get(SCALE); }
    public double radius() { return getKind().blastRadius() * getScale(); }
    public int lifetime() { return getKind().nuclear() ? 760 : 220; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(BASE_Y, 0.0F);
        builder.define(SCALE, 1.0F);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            ClientHooks.blastTick(this);
            return;
        }
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        BombType kind = getKind();
        double r = radius();
        if (!started) {
            started = true;
            start(sl, kind, r);
        }
        double front = BlastMath.front(tickCount, kind.wavefrontSpeed(), r);
        if (terrain != null && LoyalConfig.TERRAIN_DAMAGE.get()) {
            if (!terrain.done()) {
                terrain.advance(front, LoyalConfig.BLOCKS_PER_TICK.get());
            }
            if (kind.nuclear() && tickCount < 90) {
                terrain.scorch((int) (120 + r * 3), BlastMath.thermalRadius(r));
            }
        }
        if (LoyalConfig.ENTITY_DAMAGE.get()) {
            blastWave(sl, prevFront, front, r, kind);
        }
        prevFront = front;
        if (tickCount > lifetime()) {
            discard();
        }
    }

    private void start(ServerLevel sl, BombType kind, double r) {
        int surface = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(getX()), (int) Math.floor(getZ()));
        entityData.set(BASE_Y, (float) surface);
        Vec3 centre = position();
        terrain = new TerrainBlast(sl, centre, kind, r);
        if (kind.nuclear()) {
            sl.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            if (LoyalConfig.ENTITY_DAMAGE.get()) {
                thermalPulse(sl, centre, r);
            }
        } else {
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                    getX(), surface + 1.0, getZ(), 500, 4.0, 6.0, 4.0, 1.4);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), surface + 1.0, getZ(), 80, 3.0, 4.0, 3.0, 0.25);
        }
    }

    private void thermalPulse(ServerLevel sl, Vec3 centre, double r) {
        double thermal = BlastMath.thermalRadius(r);
        AABB box = new AABB(centre.x - thermal, centre.y - thermal, centre.z - thermal,
                centre.x + thermal, centre.y + thermal, centre.z + thermal);
        List<Entity> list = sl.getEntities((Entity) null, box, e -> !(e instanceof BlastEntity) && e.isAlive());
        for (Entity e : list) {
            Vec3 eye = e.getEyePosition();
            double d = eye.distanceTo(centre);
            if (d >= thermal) {
                continue;
            }
            boolean exposed = sl.clip(new ClipContext(centre, eye, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
            if (!exposed) {
                continue;
            }
            double t = 1.0 - d / thermal;
            e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), (int) (260 * t) + 40));
            float dmg = BlastMath.thermalDamage(d, thermal);
            if (dmg > 0.5F) {
                e.hurt(sl.damageSources().explosion(this, null), dmg);
            }
        }
    }

    private void blastWave(ServerLevel sl, double from, double to, double r, BombType kind) {
        if (to <= from) {
            return;
        }
        Vec3 centre = position();
        AABB box = new AABB(centre.x - to, centre.y - to, centre.z - to, centre.x + to, centre.y + to, centre.z + to);
        double fireball = r * (kind.nuclear() ? 0.18 : 0.3);
        List<Entity> list = sl.getEntities((Entity) null, box, e -> !(e instanceof BlastEntity) && e.isAlive());
        for (Entity e : list) {
            Vec3 mid = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
            double d = mid.distanceTo(centre);
            if (d <= from || d > to) {
                continue;
            }
            float dmg = BlastMath.blastDamage(d, r, fireball);
            if (dmg > 0f) {
                e.hurt(sl.damageSources().explosion(this, null), dmg);
            }
            Vec3 dir = d < 1.0E-3 ? new Vec3(0, 1, 0) : mid.subtract(centre).normalize();
            double t = Math.max(0.0, 1.0 - d / r);
            double s = 0.3 + 2.2 * t;
            e.setDeltaMovement(e.getDeltaMovement().add(dir.x * s, 0.4 + 0.6 * t, dir.z * s));
            e.hurtMarked = true;
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
