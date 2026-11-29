package com.deathamir.loyaldestroyer.registry;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.AtomicBombEntity;
import com.deathamir.loyaldestroyer.entity.BomberEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, LoyalDestroyer.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<BomberEntity>> BOMBER =
            ENTITY_TYPES.register("bomber", () -> EntityType.Builder
                    .<BomberEntity>of(BomberEntity::new, MobCategory.MISC)
                    .sized(44.0F, 10.0F)
                    .clientTrackingRange(32)
                    .updateInterval(1)
                    .build("bomber"));

    public static final DeferredHolder<EntityType<?>, EntityType<AtomicBombEntity>> ATOMIC_BOMB =
            ENTITY_TYPES.register("atomic_bomb", () -> EntityType.Builder
                    .<AtomicBombEntity>of(AtomicBombEntity::new, MobCategory.MISC)
                    .sized(8.5F, 3.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("atomic_bomb"));

    private ModEntities() {
    }
}
