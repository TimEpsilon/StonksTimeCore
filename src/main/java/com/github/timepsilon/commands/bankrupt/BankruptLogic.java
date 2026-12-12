package com.github.timepsilon.commands.bankrupt;

import com.github.timepsilon.debt.DebtData;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;

import java.util.Collection;

public class BankruptLogic {

    public static int getBankrupt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        DebtData data = DebtData.getPlayerDebtData(ctx.getSource().getServer());

        int last = 0;
        for (GameProfile player : players) {
            int amount = data.getBankruptAmount(player.getId());
            last = amount;
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.get_bankrupt",
                    player.getName(), amount), false);
        }
        return last;
    }

    public static int setBankrupt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int amount = IntegerArgumentType.getInteger(ctx, "value");

        for (GameProfile player : players) {
            DebtData.getPlayerDebtData(ctx.getSource().getServer()).setBankruptAmount(player.getId(), amount);
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.set_bankrupt",
                    player.getName(), amount), false);
        }
        return amount;
    }

    public static int addBankrupt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        int amount = IntegerArgumentType.getInteger(ctx, "value");

        for (GameProfile player : players) {
            DebtData.getPlayerDebtData(ctx.getSource().getServer()).addBankruptAmount(player.getId(), amount);
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.add_bankrupt",
                    amount, player.getName()), false);
        }
        return amount;
    }
}
