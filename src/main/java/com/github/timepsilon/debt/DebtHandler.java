package com.github.timepsilon.debt;

import com.github.timepsilon.Core;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.sounds.ModSounds;
import com.github.timepsilon.time.PlayerOutData;
import com.github.timepsilon.time.PlayerOutHandler;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.neoforged.neoforge.common.UsernameCache;

import java.awt.*;
import java.util.UUID;

import static com.github.timepsilon.debt.DebtData.getPlayerDebtData;
import static com.github.timepsilon.utils.FileManager.readPlaytimeFromFile;

public class DebtHandler {

    public static void startDebt(MinecraftServer server, UUID uuid) {
        DebtData debtData = getPlayerDebtData(server);
        String username = UsernameCache.getLastKnownUsername(uuid);

        debtData.addBankruptAmount(uuid,1);

        float debt = timePlayedDebt(server, uuid) + bankruptcyDebt(server, uuid); // in seconds
        debtData.setDebt(uuid, debt * STCConfigServer.CONFIG.TIME_TO_MONEY.get());

        Core.LOGGER.info("{} started a debt with {} M-Cents", username, debt);
    }

    public static void tickDebt(ServerPlayer player, BankAccount account) {
        // this only ticks when the player is online
        DebtData debtData = getPlayerDebtData(player.getServer());
        debtData.addDebt(player.getUUID(),(float) (1+STCConfigServer.CONFIG.DEBT_INTEREST.getAsDouble()) * STCConfigServer.CONFIG.TIME_TO_MONEY.get()); // tick 1.5s in money
        debtData.addDebt(player.getUUID(), (float) -account.getBalance()); // switch account money to debt
        account.setBalance(0);

        if (debtData.getDebt(player.getUUID()) < 0) {
            // The debt has been paid
            recoverFromDebt(player, account, debtData);
        }
    }

    public static void recoverFromDebt(ServerPlayer player, BankAccount account, DebtData debtData) {
        String username = player.getGameProfile().getName();

        // The player gets what they paid too much of their debt + a donation (30mins)
        account.setBalance((int) -debtData.getDebt(player.getUUID()) + STCConfigServer.CONFIG.FREE_MONEY_GRACE.get() * STCConfigServer.CONFIG.TIME_TO_MONEY.get());
        debtData.setDebt(player.getUUID(), 0);

        PlayerOutHandler.setOut(player,false);

        Core.LOGGER.info("{} has paid their debt", username);

        for (ServerPlayer p : player.getServer().getPlayerList().getPlayers()) {
            // Global chat message
            p.sendSystemMessage(
                    Component.translatable("info.stonkstimecore.player_is_graced", username)
                            .withColor(Color.GREEN.getRGB()));
        }

        player.sendSystemMessage(Component.translatable("info.stonkstimecore.self_is_graced", player.getName())
                .withColor(Color.GRAY.getRGB())
                .withStyle(ChatFormatting.ITALIC));


    }

    public static float timePlayedDebt(MinecraftServer server, UUID uuid) {
        // Online -> read from memory
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        String username = UsernameCache.getLastKnownUsername(uuid);

        int t; // playtime in seconds
        if (player != null) {
            t = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME))/20;
        } else {
            // Offline -> read from file
            t = readPlaytimeFromFile(server, uuid);
        }

        Core.LOGGER.info("{} played a total of {}s", username, t);
        // debt = D * ln_2(1 + h/H) with H = 6h and D = 4h
        return (float) (STCConfigServer.CONFIG.TIME_PLAYED_DEBT_COEFFICIENT.getAsDouble()
                * Math.log(1 + t / 3600f / STCConfigServer.CONFIG.TIME_PLAYED_DEBT_TIME.getAsDouble())
                / Math.log(2)) * 3600;
    }

    public static float bankruptcyDebt(MinecraftServer server, UUID uuid) {
        DebtData debtData = getPlayerDebtData(server);
        String username = UsernameCache.getLastKnownUsername(uuid);

        int N = debtData.getBankruptAmount(uuid) - 1; // Do not count current bankrupt
        Core.LOGGER.info("{} got bankrupted a total of {} times", username, N+1);
        return (float) (N * STCConfigServer.CONFIG.BANKRUPT_DEBT_COEFFICIENT.getAsDouble()) * 3600;
    }
}
