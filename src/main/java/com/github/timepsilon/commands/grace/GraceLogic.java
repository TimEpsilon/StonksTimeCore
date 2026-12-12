package com.github.timepsilon.commands.grace;

import com.github.timepsilon.debt.DebtData;
import com.github.timepsilon.utils.TimeUtils;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;

import java.util.Collection;

public class GraceLogic {

    public static int getGrace(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        DebtData data = DebtData.getPlayerDebtData(ctx.getSource().getServer());

        int last = 0;
        for (GameProfile player : players) {
            int seconds = data.getGracePeriod(player.getId());
            last = seconds;
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.get_grace",
                    player.getName(), TimeUtils.secondsToTime(seconds)), false);
        }
        return last;
    }

    public static int setGrace(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int seconds = IntegerArgumentType.getInteger(ctx, "value");

        for (GameProfile player : players) {
            DebtData.getPlayerDebtData(ctx.getSource().getServer()).setGracePeriod(player.getId(), seconds);
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.set_grace",
                    player.getName(), TimeUtils.secondsToTime(seconds)), false);
        }
        return seconds;
    }

    public static int addGrace(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int seconds = IntegerArgumentType.getInteger(ctx, "value");

        for (GameProfile player : players) {
            DebtData.getPlayerDebtData(ctx.getSource().getServer()).addGracePeriod(player.getId(), seconds);
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.add_grace",
                    TimeUtils.secondsToTime(seconds), player.getName()), false);
        }
        return seconds;
    }
}
