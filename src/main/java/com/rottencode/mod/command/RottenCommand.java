package com.rottencode.mod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.rottencode.mod.data.RottenWorldData;
import com.rottencode.mod.events.RottenEventHandler;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

public class RottenCommand {
    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("rc")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("skip")
                .then(Commands.argument("minutes", IntegerArgumentType.integer(1, 1000))
                    .executes(ctx -> {
                        int mins = IntegerArgumentType.getInteger(ctx, "minutes");
                        RottenWorldData data = RottenWorldData.get(ctx.getSource().getLevel());
                        data.totalTicks += mins * 1200L;
                        data.corruption += mins * 5;
                        data.setDirty();
                        ctx.getSource().sendSuccess(new StringTextComponent(
                            "[0.0.14a] +" + mins + "m (total=" + (data.totalTicks / 1200L) + "m)")
                            .withStyle(TextFormatting.GRAY), false);
                        return 1;
                    })))
            .then(Commands.literal("blk")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrException();
                    RottenEventHandler.forceBlkJoinAndSpawn(p);
                    return 1;
                }))
            .then(Commands.literal("event")
                .then(Commands.argument("name", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrException();
                        String name = StringArgumentType.getString(ctx, "name");
                        if (!RottenEventHandler.triggerNamedEvent(p, name)) {
                            ctx.getSource().sendFailure(new StringTextComponent("Unknown: " + name));
                            return 0;
                        }
                        return 1;
                    }))));
    }
}
