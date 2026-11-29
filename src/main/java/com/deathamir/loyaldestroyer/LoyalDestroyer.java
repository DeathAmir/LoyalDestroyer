package com.deathamir.loyaldestroyer;

import com.deathamir.loyaldestroyer.registry.ModCreativeTabs;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.deathamir.loyaldestroyer.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LoyalDestroyer.MOD_ID)
public final class LoyalDestroyer {
    public static final String MOD_ID = "loyaldestroyer";

    public LoyalDestroyer() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.CREATIVE_TABS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
    }
}
