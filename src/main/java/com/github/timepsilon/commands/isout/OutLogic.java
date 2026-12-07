package com.github.timepsilon.commands.isout;

import com.github.timepsilon.bankruptcy.BankruptcyManager;
import com.github.timepsilon.bankruptcy.BankruptcyState;
import com.github.timepsilon.time.PlayerOutData;
import com.github.timepsilon.time.PlayerOutHandler;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.UUID;

public class OutLogic {

    public static int getOut(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        PlayerOutData timer = PlayerOutData.getPlayerOutData(ctx.getSource().getServer());

        boolean isOut = players.stream()
                .map(player -> timer.isOut(player.getId()))
                .reduce(true, (a, b) -> a && b);

        ctx.getSource().sendSuccess(() -> Component.literal(String.valueOf(isOut)), false);
        return isOut ? 1 : 0;
    }

    public static int setOut(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        boolean out = BoolArgumentType.getBool(ctx, "boolean");

        for (GameProfile player : players) {
            BankruptcyManager.setBankrupt(ctx.getSource().getServer(), player.getId(), out);
            ServerPlayer sPlayer = tryGettingPlayer(ctx.getSource().getServer(), player.getId());
            if (sPlayer != null) {
                // player is online -> add client effects
                PlayerOutHandler.setOut(sPlayer, out);
                // Bankrupt like any other: the inventory is pawned
                if (out) com.github.timepsilon.bankruptcy.Confiscation.confiscate(sPlayer);
            } else {
                // player is offline -> purely server side
                PlayerOutHandler.setOut(player.getId(), out);
            }


            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.update_out", player.getName(), String.valueOf(out)), false);
        }

        return out ? 1 : 0;
    }

    public static int clearMaluses(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<GameProfile> players = GameProfileArgument.getGameProfiles(ctx, "player");
        for (GameProfile player : players) {
            BankruptcyManager.clearMaluses(ctx.getSource().getServer(), player.getId());
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.clear_maluses", player.getName()), false);
        }
        return players.size();
    }

    /** Shows a random ad to the online players, bankrupt or not, after "Ad in X s" for the given seconds */
    public static int showAd(CommandContext<CommandSourceStack> ctx, int countdown) throws CommandSyntaxException {
        int shown = 0;
        for (GameProfile player : GameProfileArgument.getGameProfiles(ctx, "player")) {
            ServerPlayer sPlayer = tryGettingPlayer(ctx.getSource().getServer(), player.getId());
            if (sPlayer == null) {
                ctx.getSource().sendFailure(Component.translatable("commands.stonkstimecore.ad_offline", player.getName()));
                continue;
            }
            BankruptcyManager.showAd(sPlayer, countdown);
            shown++;
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.ad_shown", player.getName()), false);
        }
        return shown;
    }

    public static int getDebt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        BankruptcyState state = BankruptcyState.get(ctx.getSource().getServer());
        int total = 0;
        for (GameProfile player : GameProfileArgument.getGameProfiles(ctx, "player")) {
            int debt = state.getDebt(player.getId());
            boolean permanent = state.isPermanent(player.getId());
            total += debt;
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.stonkstimecore.debt", player.getName(), debt, String.valueOf(permanent)), false);
        }
        return total;
    }

    public static ServerPlayer tryGettingPlayer(MinecraftServer server, UUID uuid) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.getUUID().equals(uuid)) {
                return player;
            }
        }
        return null;
    }
}
