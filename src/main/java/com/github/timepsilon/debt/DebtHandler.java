package com.github.timepsilon.debt;

import com.github.timepsilon.Core;
import com.github.timepsilon.attributes.ModAttributes;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.mobeffect.ModMobEffects;
import com.github.timepsilon.mobeffect.effects.NoElytraEffect;
import com.github.timepsilon.sounds.ModSounds;
import com.github.timepsilon.time.PlayerOutData;
import com.github.timepsilon.time.PlayerOutHandler;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.UsernameCache;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.awt.*;
import java.util.UUID;

import static com.github.timepsilon.debt.DebtData.getPlayerDebtData;
import static com.github.timepsilon.utils.FileManager.readPlaytimeFromFile;

@EventBusSubscriber(modid = Core.MODID)
public class DebtHandler {

    public static final ResourceLocation GRACE_SCT = ResourceLocation.fromNamespaceAndPath(Core.MODID, "grace_sct");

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

        // Always active no elytra
        player.addEffect(new MobEffectInstance(ModMobEffects.NO_ELYTRA,300));

        if (debtData.getDebt(player.getUUID()) < 0) {
            // The debt has been paid
            recoverFromDebt(player, account, debtData);
        }
    }

    public static void tickSctGrace(ServerPlayer player) {
        DebtData data = getPlayerDebtData(player.server);
        int left = data.getGracePeriod(player.getUUID());
        if (left > 0) data.addGracePeriod(player.getUUID(), -1);

        syncSctGrace(player);
    }

    public static void syncSctGrace(ServerPlayer player) {
        AttributeInstance attribute = player.getAttribute(ModAttributes.SCT_FACTOR);
        if (attribute == null) return;

        boolean active = getPlayerDebtData(player.server).getGracePeriod(player.getUUID()) > 0;
        if (active && !attribute.hasModifier(GRACE_SCT)) {
            attribute.addTransientModifier(new AttributeModifier(
                    GRACE_SCT, -STCConfigServer.CONFIG.SELL_MALUS_GRACE.get(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!active && attribute.hasModifier(GRACE_SCT)) {
            attribute.removeModifier(GRACE_SCT);
        }
    }

    public static void recoverFromDebt(ServerPlayer player, BankAccount account, DebtData debtData) {
        String username = player.getGameProfile().getName();

        // The player gets back the surplus of their debt + a donation (30mins)
        account.setBalance((int) -debtData.getDebt(player.getUUID()) + STCConfigServer.CONFIG.FREE_MONEY_GRACE.get() * STCConfigServer.CONFIG.TIME_TO_MONEY.get());
        debtData.setDebt(player.getUUID(), 0);

        // turns bankrupt status to off
        PlayerOutHandler.setOut(player,false);

        // remove all effect
        player.removeAllEffects();

        // Add 4h long -20% SCT grace period
        debtData.setGracePeriod(player.getUUID(), STCConfigServer.CONFIG.DURATION_GRACE.get());
        syncSctGrace(player);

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

        player.getServer().overworld().playSound(null, 0,0,0, SoundRegistry.HOLY_CAST, SoundSource.PLAYERS, 10000.0f, 1.8f);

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

    @SubscribeEvent
    public static void onEffectRemoval(MobEffectEvent.Remove event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (PlayerOutData.getPlayerOutData(player.server).isOut(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncSctGrace(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncSctGrace(player);
        }
    }
}
