package com.deathamir.loyaldestroyer.registry;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LoyalDestroyer.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.loyaldestroyer"))
                    .icon(() -> new ItemStack(ModItems.B29.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.B29.get());
                        output.accept(ModItems.B52H.get());
                        output.accept(ModItems.LITTLE_BOY.get());
                        output.accept(ModItems.FAT_MAN.get());
                        output.accept(ModItems.TSAR_BOMBA.get());
                        output.accept(ModItems.GBU_57_MOP.get());
                        output.accept(ModItems.CALL_OF_MEMBERS.get());
                        output.accept(ModItems.TARGET.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
