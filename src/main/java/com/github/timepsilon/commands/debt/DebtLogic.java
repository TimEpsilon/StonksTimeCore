package com.github.timepsilon.commands.debt;


import com.github.timepsilon.config.STCConfigServer;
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

public class DebtLogic {

    public static int getDebt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int seconds = players.stream()
                .mapToInt(p -> (int) (DebtData.getPlayerDebtData(ctx.getSource().getServer()).getDebt(p.getId())
                        / STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt()))
                .sum();

        ctx.getSource().sendSuccess(() -> Component.literal(TimeUtils.secondsToTime(seconds)), false);
        return seconds;
    }

    public static int setDebt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int seconds = IntegerArgumentType.getInteger(ctx, "value");

        for (GameProfile player : players) {
            DebtData.getPlayerDebtData(ctx.getSource().getServer()).setDebt(player.getId(), seconds * STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt());
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.set_debt",player.getName(), TimeUtils.secondsToTime(seconds)), false);
        }
        return seconds;
    }

    public static int addDebt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int seconds = IntegerArgumentType.getInteger(ctx, "value");

        for (GameProfile player : players) {
            DebtData.getPlayerDebtData(ctx.getSource().getServer()).addDebt(player.getId(), seconds * STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt());
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.add_debt",seconds,player.getName()), false);
        }
        return seconds;
    }
}
