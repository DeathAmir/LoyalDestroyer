package com.deathamir.loyaldestroyer;

import com.deathamir.loyaldestroyer.registry.ModCreativeTabs;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(LoyalDestroyer.MOD_ID)
public final class LoyalDestroyer {
    public static final String MOD_ID = "loyaldestroyer";

    public LoyalDestroyer(IEventBus modBus, ModContainer container) {
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModCreativeTabs.CREATIVE_TABS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, LoyalConfig.SPEC);
    }
}
