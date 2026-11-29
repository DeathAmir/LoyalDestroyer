package com.deathamir.loyaldestroyer.registry;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.entity.BombKind;
import com.deathamir.loyaldestroyer.item.BombItem;
import com.deathamir.loyaldestroyer.item.BomberItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LoyalDestroyer.MOD_ID);

    public static final DeferredItem<Item> BOMBER = ITEMS.register("bomber",
            () -> new BomberItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> FAT_MAN = ITEMS.register("fat_man",
            () -> new BombItem(BombKind.FAT_MAN, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> LITTLE_BOY = ITEMS.register("little_boy",
            () -> new BombItem(BombKind.LITTLE_BOY, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> TSAR_BOMBA = ITEMS.register("tsar_bomba",
            () -> new BombItem(BombKind.TSAR_BOMBA, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> GBU_57_MOP = ITEMS.register("gbu_57_mop",
            () -> new BombItem(BombKind.GBU_57_MOP, new Item.Properties().stacksTo(16)));

    private ModItems() {
    }
}
