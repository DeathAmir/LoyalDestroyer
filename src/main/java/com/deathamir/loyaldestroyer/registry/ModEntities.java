package com.deathamir.loyaldestroyer.registry;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import com.deathamir.loyaldestroyer.entity.BlastEntity;
import com.deathamir.loyaldestroyer.entity.BombEntity;
import com.deathamir.loyaldestroyer.entity.WaterSplashEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, LoyalDestroyer.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<AircraftEntity>> B29 =
            ENTITY_TYPES.register("b29", () -> EntityType.Builder
                    .<AircraftEntity>of((t, l) -> new AircraftEntity(t, l, AircraftType.B29), MobCategory.MISC)
                    .sized(7.0F, 4.7F).clientTrackingRange(64).updateInterval(1).fireImmune().build("b29"));

    public static final DeferredHolder<EntityType<?>, EntityType<AircraftEntity>> B52H =
            ENTITY_TYPES.register("b52h", () -> EntityType.Builder
                    .<AircraftEntity>of((t, l) -> new AircraftEntity(t, l, AircraftType.B52H), MobCategory.MISC)
                    .sized(9.0F, 5.2F).clientTrackingRange(64).updateInterval(1).fireImmune().build("b52h"));

    public static final DeferredHolder<EntityType<?>, EntityType<BombEntity>> BOMB =
            ENTITY_TYPES.register("bomb", () -> EntityType.Builder
                    .<BombEntity>of(BombEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(16).updateInterval(1).fireImmune().build("bomb"));

    public static final DeferredHolder<EntityType<?>, EntityType<WaterSplashEntity>> WATER_SPLASH =
            ENTITY_TYPES.register("water_splash", () -> EntityType.Builder
                    .<WaterSplashEntity>of(WaterSplashEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(48).updateInterval(1).noSave()
                    .build("water_splash"));

    public static final DeferredHolder<EntityType<?>, EntityType<BlastEntity>> BLAST =
            ENTITY_TYPES.register("blast", () -> EntityType.Builder
                    .<BlastEntity>of(BlastEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(64).updateInterval(20).fireImmune().noSave()
                    .build("blast"));

    public static DeferredHolder<EntityType<?>, EntityType<AircraftEntity>> aircraft(AircraftType type) {
        return type == AircraftType.B29 ? B29 : B52H;
    }

    private ModEntities() {
    }
}
