package com.deathamir.loyaldestroyer.command;

import com.deathamir.loyaldestroyer.LoyalDestroyer;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.entity.BlastEntity;
import com.deathamir.loyaldestroyer.entity.BombEntity;
import com.deathamir.loyaldestroyer.registry.ModEntities;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;

/** /loyaldestroyer blast|drop &lt;bomb&gt; - handy for testing the effects without flying. */
@EventBusSubscriber(modid = LoyalDestroyer.MOD_ID)
public final class LoyalCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var ids = Arrays.stream(BombType.values()).map(BombType::id).toList();
        event.getDispatcher().register(Commands.literal("loyaldestroyer")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("blast").then(Commands.argument("bomb", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(ids, b))
                        .executes(c -> blast(c))))
                .then(Commands.literal("drop").then(Commands.argument("bomb", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(ids, b))
                        .executes(c -> drop(c)))));
    }

    private static BombType parse(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "bomb");
        for (BombType t : BombType.values()) {
            if (t.id().equals(id)) {
                return t;
            }
        }
        return null;
    }

    private static int blast(CommandContext<CommandSourceStack> c) {
        BombType type = parse(c);
        if (type == null) {
            c.getSource().sendFailure(Component.literal("Unknown bomb"));
            return 0;
        }
        ServerLevel level = c.getSource().getLevel();
        Vec3 p = c.getSource().getPosition();
        BlastEntity blast = ModEntities.BLAST.get().create(level);
        if (blast == null) {
            return 0;
        }
        blast.setKind(type);
        blast.setPos(p.x, p.y + (type.nuclear() ? type.burstHeight() * 0.5 : 0.0), p.z);
        level.addFreshEntity(blast);
        c.getSource().sendSuccess(() -> Component.literal("Detonated " + type.id()), true);
        return 1;
    }

    private static int drop(CommandContext<CommandSourceStack> c) {
        BombType type = parse(c);
        if (type == null) {
            c.getSource().sendFailure(Component.literal("Unknown bomb"));
            return 0;
        }
        ServerLevel level = c.getSource().getLevel();
        Vec3 p = c.getSource().getPosition();
        BombEntity bomb = ModEntities.BOMB.get().create(level);
        if (bomb == null) {
            return 0;
        }
        bomb.setKind(type);
        bomb.setPos(p.x, p.y + 220.0, p.z);
        bomb.setXRot(90.0F);
        level.addFreshEntity(bomb);
        c.getSource().sendSuccess(() -> Component.literal("Dropped " + type.id() + " from 220 blocks"), true);
        return 1;
    }

    private LoyalCommands() {
    }
}
