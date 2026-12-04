package com.deathamir.loyaldestroyer.registry;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.item.AircraftItem;
import com.deathamir.loyaldestroyer.item.BombItem;
import com.deathamir.loyaldestroyer.item.CallOfMembersItem;
import com.deathamir.loyaldestroyer.item.TargetItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LoyalDestroyer.MOD_ID);

    public static final DeferredItem<Item> B29 = ITEMS.register("b29",
            () -> new AircraftItem(AircraftType.B29, ModEntities.B29, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> B52H = ITEMS.register("b52h",
            () -> new AircraftItem(AircraftType.B52H, ModEntities.B52H, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> LITTLE_BOY = bomb(BombType.LITTLE_BOY);
    public static final DeferredItem<Item> FAT_MAN = bomb(BombType.FAT_MAN);
    public static final DeferredItem<Item> TSAR_BOMBA = bomb(BombType.TSAR_BOMBA);
    public static final DeferredItem<Item> GBU_57_MOP = bomb(BombType.GBU_57_MOP);
    public static final DeferredItem<Item> CALL_OF_MEMBERS = ITEMS.register("call_of_members",
            () -> new CallOfMembersItem(new Item.Properties()));
    public static final DeferredItem<Item> TARGET = ITEMS.register("target",
            () -> new TargetItem(new Item.Properties().stacksTo(16)));

    private static DeferredItem<Item> bomb(BombType type) {
        return ITEMS.register(type.id(), () -> new BombItem(type, new Item.Properties().stacksTo(16)));
    }

    public static Item itemFor(BombType type) {
        return switch (type) {
            case LITTLE_BOY -> LITTLE_BOY.get();
            case FAT_MAN -> FAT_MAN.get();
            case TSAR_BOMBA -> TSAR_BOMBA.get();
            case GBU_57_MOP -> GBU_57_MOP.get();
        };
    }

    private ModItems() {
    }
}
