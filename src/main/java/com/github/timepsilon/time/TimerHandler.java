package com.github.timepsilon.time;

import com.github.timepsilon.Core;
import com.github.timepsilon.commands.timer.TimerLogic;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.config.SqlStatsGate;
import com.github.timepsilon.database.MoneyDatabase;
import com.github.timepsilon.debt.BankruptcyAds;
import com.github.timepsilon.debt.DebtData;
import com.github.timepsilon.debt.DebtHandler;
import com.github.timepsilon.packets.server.TimerInfoPacket;
import com.github.timepsilon.packets.server.TimerSyncPacket;
import com.github.timepsilon.utils.GuideBook;
import com.github.timepsilon.utils.HealthUtils;
import com.github.timepsilon.utils.TimeUtils;
import dev.ithundxr.createnumismatics.Numismatics;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import dev.ithundxr.createnumismatics.content.backend.Coin;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.github.timepsilon.time.PlayerOutHandler.setLowHp;

@EventBusSubscriber(modid = Core.MODID)
public class TimerHandler {

    public static final ResourceLocation TIME_HP = ResourceLocation.fromNamespaceAndPath(Core.MODID, "time_hp");
    public static final ResourceKey<DamageType> OUT_OF_TIME_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Core.MODID, "out_of_time"));
    private static List<Item> coinList;

    private static List<Item> getCoinList() {
        if (coinList == null) {
            coinList = Arrays.stream(Coin.values()).map(coin -> coin.asStack().getItem()).toList();
        }
        return coinList;
    }

    /**
     * Executed every second (if player not out):
     * <ul>
     *   <li>The player's account is charged the MCoins equivalent of 1 second.</li>
     *   <li>The money is converted into time.</li>
     *   <li>If time is 0 -> set player as out</li>
     * </ul>
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.serverLevel().getGameTime() % 20 == 0)) return;
        if (!TimerLogic.shouldTimerRun) return;

        UUID uuid = player.getUUID();
        MinecraftServer level = player.server;
        PlayerOutData timer = PlayerOutData.getPlayerOutData(level);
        BankAccount account = Numismatics.BANK.getOrCreateAccount(uuid, BankAccount.Type.PLAYER);
        DebtData debtData = DebtData.getPlayerDebtData(level);

        if (timer.isOut(uuid)) {
            DebtHandler.tickDebt(player, account);
            // The debt may have just been paid back
            if (!timer.isOut(uuid)) return;

            // The debt is stored in money: the timer shows it in seconds, the money row in M-Cents
            int debtMoney = (int) Math.ceil(debtData.getDebt(uuid));
            sendOverlayPacket(player,
                    (int) Math.ceil(debtData.getDebt(uuid) / STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt()),
                    debtMoney,
                    true);
            setLowHp(player);
            MalusManager.drawRandomMalus(player);
            BankruptcyAds.tick(player);
            return; // Time stops for out people
        }
        BankruptcyAds.forget(uuid);

        // Tick for just out of bankruptcy players
        DebtHandler.tickSctGrace(player);

        // Decrease account by 1s
        account.deduct(STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt(), true);

        // Convert money to seconds
        int seconds = account.getBalance() / STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt();

        // Update Overlay
        sendOverlayPacket(player, seconds, account.getBalance(), timer.isOut(uuid));

        // Alert player if almost out
        if ((seconds < 30) && (seconds > 0)) noMoreTime(player, seconds);

        // HP logic
        HPLogic(seconds,player);

        // Hurt when no time. Its own damage type, which bypasses the armor: a lethal hit would break every
        // worn piece before it could be pawned in the vault
        if (account.getBalance() <= 0) player.hurt(
                new DamageSource(player.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(OUT_OF_TIME_DAMAGE)),
                HealthUtils.LETHAL_DAMAGE);
    }

    /**
     * Logic for giving a player time / money on first join
     */
    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BankAccount account = Numismatics.BANK.getOrCreateAccount(player.getUUID(), BankAccount.Type.PLAYER);
        MinecraftServer level = player.server;
        PlayerOutData timer = PlayerOutData.getPlayerOutData(level);

        // Setup for HP
        if (!player.getAttribute(Attributes.MAX_HEALTH).hasModifier(TIME_HP)) {
            AttributeModifier timeHPModifier = new AttributeModifier(TIME_HP, 0, AttributeModifier.Operation.ADD_VALUE);
            player.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(timeHPModifier);
        }

        // Setup for players with no money
        // If the player is not in the map, we assume that it's their first time connecting
        if (!timer.getPlayerIsOut().containsKey(player.getUUID())) {
            Core.LOGGER.info("{} joined for the first time. {}s have been added to their timer", player.getName(), STCConfigServer.CONFIG.BASE_TIME.getAsInt());
            account.setBalance(STCConfigServer.CONFIG.BASE_TIME.getAsInt() * STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt());
            PlayerOutHandler.setOut(player, false);
            GuideBook.give(player);
        }
    }

    /**
    * Penalize death by losing n% of total money
     **/
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        BankAccount account = Numismatics.BANK.getOrCreateAccount(player.getUUID(), BankAccount.Type.PLAYER);
        PlayerOutData timer = PlayerOutData.getPlayerOutData(player.getServer());

        // Dying while bankrupt changes nothing: no new debt, no new confiscation
        if (timer.isOut(player.getUUID())) return;

        // If time is now 0 -> set as out, preventing timer to update
        if (account.getBalance() <= 0) {
            PlayerOutHandler.setOut(player, true);
            return; // no money left to lose
        }

        // Lose 10% of player money (leaving a minimum of 10 remaining seconds)
        TimeUtils.loseAndExplodeOnDeath(account, player, event.getSource().getWeaponItem());
    }

    @SubscribeEvent
    public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        BankruptcyAds.forget(event.getEntity().getUUID());
        if (SqlStatsGate.isEnabled()) {
            MoneyDatabase.getDatabase().saveBanks();
        }
    }

    @SubscribeEvent
    public static void onMoneyPickup(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;

        ItemEntity itemEntity = event.getItemEntity();
        if (itemEntity.hasPickUpDelay()) return; // prevents calling the event multiple times before pickup
        ItemStack itemStack = itemEntity.getItem();

        Coin matched = null;
        for (Coin coin : Coin.values()) {
            if (coin.asStack().getItem().equals(itemStack.getItem())) {
                matched = coin;
                break;
            }
        }
        if (matched == null) return;

        // A bankrupt player has no running account: coins can't be picked up
        if (PlayerOutData.getPlayerOutData(player.server).isOut(player.getUUID())) {
            event.setCanPickup(TriState.FALSE);
            return;
        }

        BankAccount account = Numismatics.BANK.getOrCreateAccount(player.getUUID(), BankAccount.Type.PLAYER);
        int amount = itemStack.getCount();
        int total = matched.value * amount;

        itemEntity.discard();
        event.setCanPickup(TriState.FALSE);
        account.deposit(total);
        TimerHandler.sendInfoPacket(player, "+"+(total)+"\u9000");
    }

    public static void HPLogic(int seconds, ServerPlayer player) {
        if (STCConfigServer.CONFIG.DANGER_TIME.getAsInt() > seconds || seconds > STCConfigServer.CONFIG.SAFE_TIME.getAsInt()) {
            int hp = TimeUtils.howMuchHP(seconds);
            if (!player.getAttribute(Attributes.MAX_HEALTH).hasModifier(TIME_HP)) {
                AttributeModifier timeHPModifier = new AttributeModifier(TIME_HP, 0, AttributeModifier.Operation.ADD_VALUE);
                player.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(timeHPModifier);
            }

            if ((hp != player.getAttribute(Attributes.MAX_HEALTH).getModifier(TIME_HP).amount())) {
                AttributeModifier timeHPModifier = new AttributeModifier(TIME_HP, hp, AttributeModifier.Operation.ADD_VALUE);
                player.getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(timeHPModifier);
            }
        } else if (player.getAttribute(Attributes.MAX_HEALTH).hasModifier(TIME_HP)) {
            player.getAttribute(Attributes.MAX_HEALTH).removeModifier(TIME_HP);
        }
    }

    public static void noMoreTime(ServerPlayer player, int time) {
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("⚠ : " + time + "s").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
        ));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("info.stonkstimecore.out_of_time").withStyle(ChatFormatting.RED)
        ));
        player.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 3f, 1.5f - 1.0f/29f * (time-1));
    }

    public static void sendOverlayPacket(ServerPlayer player, int time, int money, boolean isOut) {
        int graceSeconds = DebtData.getPlayerDebtData(player.server).getGracePeriod(player.getUUID());
        CatnipServices.NETWORK.sendToClient(player, new TimerSyncPacket(time, money, isOut, graceSeconds));
    }

    public static void sendInfoPacket(ServerPlayer player, String message) {
        CatnipServices.NETWORK.sendToClient(player, new TimerInfoPacket(message));
    }
}
