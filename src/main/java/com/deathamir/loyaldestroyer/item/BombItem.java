package com.deathamir.loyaldestroyer.item;

import com.deathamir.loyaldestroyer.core.BombType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Ammunition for the bomb bay. Right-click an aircraft while holding it to load. */
public class BombItem extends Item {
    private final BombType type;

    public BombItem(BombType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public BombType type() {
        return type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(type.nuclear() ? "tooltip.loyaldestroyer.nuclear"
                : "tooltip.loyaldestroyer.penetrator", type.blastRadius()));
        tooltip.add(Component.translatable("tooltip.loyaldestroyer.size",
                String.format("%.2f", type.length()), String.format("%.2f", type.diameter())));
        tooltip.add(Component.translatable("tooltip.loyaldestroyer.load"));
    }
}
