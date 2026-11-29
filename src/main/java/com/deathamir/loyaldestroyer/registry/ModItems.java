package com.deathamir.loyaldestroyer.registry;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.item.BomberItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LoyalDestroyer.MOD_ID);

    public static final DeferredItem<Item> BOMBER = ITEMS.register("bomber",
            () -> new BomberItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }
}
