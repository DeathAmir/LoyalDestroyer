package com.deathamir.loyaldestroyer.item;

import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

public class AircraftItem extends Item {
    private final AircraftType type;
    private final DeferredHolder<EntityType<?>, EntityType<AircraftEntity>> entityType;

    public AircraftItem(AircraftType type, DeferredHolder<EntityType<?>, EntityType<AircraftEntity>> entityType,
                        Properties properties) {
        super(properties);
        this.type = type;
        this.entityType = entityType;
    }

    public AircraftType type() {
        return type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        AircraftEntity aircraft = entityType.get().create(level);
        if (aircraft == null) {
            return InteractionResult.FAIL;
        }
        boolean placed = false;
        for (int lift = 0; lift < 4 && !placed; lift++) {
            aircraft.moveTo(pos.getX() + 0.5, pos.getY() + lift, pos.getZ() + 0.5, context.getRotation(), 0.0F);
            placed = level.noCollision(aircraft);
        }
        Player player = context.getPlayer();
        if (!placed) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.loyaldestroyer.no_space"), true);
            }
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(aircraft);
        if (player == null || !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.loyaldestroyer.aircraft_" + type.id()));
        tooltip.add(Component.translatable("tooltip.loyaldestroyer.controls"));
    }
}
