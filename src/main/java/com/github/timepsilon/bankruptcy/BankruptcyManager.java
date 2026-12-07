package com.github.timepsilon.bankruptcy;

import com.github.timepsilon.Core;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.time.PlayerOutHandler;
import com.github.timepsilon.time.TimerHandler;
import dev.ithundxr.createnumismatics.content.backend.BankAccount;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Negative time: at 0s a player goes bankrupt, starts with a debt, and the time runs backwards faster than usual
 * until they pay it back. Sinking deeper and deeper gives maluses, lifted once the debt is paid back, then a final bankruptcy.
 */
@EventBusSubscriber(modid = Core.MODID)
public final class BankruptcyManager {

    /** The first ad shows up this many seconds after going bankrupt, then every configured interval */
    private static final int FIRST_AD_DELAY = 20;
    /** Seconds of "Ad in X s" above the timer before an ad shows up */
    public static final int AD_COUNTDOWN = 10;
    /** Seconds given back to a player left out by the old system, before they go bankrupt the new way */
    private static final int MIGRATION_SECONDS = 5;
    /** The health malus never takes the max health under one heart */
    private static final double MIN_MAX_HEALTH = 2;
    /** Seconds each player has spent bankrupt since this server started, for the ads */
    private static final java.util.Map<UUID, Integer> SECONDS_BANKRUPT = new java.util.HashMap<>();

    private BankruptcyManager() {}

    private static int timeToMoney() {
        return STCConfigServer.CONFIG.TIME_TO_MONEY.getAsInt();
    }

    /** Initial debt (money) and speed of a bankruptcy */
    record Terms(int initialDebt, int speed) {}

    private static int baseInitialDebt() {
        return (int) Math.min(Integer.MAX_VALUE, (long) STCConfigServer.CONFIG.BANKRUPTCY_INITIAL_DEBT.getAsInt() * timeToMoney());
    }

    /** Hours the player has played on this world, from the vanilla statistic */
    private static double hoursPlayed(ServerPlayer player) {
        return player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) / 72_000.0;
    }

    /** The terms of a bankruptcy starting now, scaled on the time the player has played */
    static Terms terms(ServerPlayer player) {
        double scale = BankruptcyMath.scale(hoursPlayed(player),
                STCConfigServer.CONFIG.BANKRUPTCY_SCALE_HOURS.getAsInt(), STCConfigServer.CONFIG.BANKRUPTCY_SCALE_MAX.get());
        // Scaling disabled: the base values for everyone
        double factor = STCConfigServer.CONFIG.BANKRUPTCY_SCALE_HOURS.getAsInt() <= 0 ? 1
                : BankruptcyMath.factor(scale, STCConfigServer.CONFIG.BANKRUPTCY_NEWCOMER_FACTOR.get());
        long initial = BankruptcyMath.scaledInitialDebt(baseInitialDebt(), factor);
        // Never at the final bankruptcy straight away, whatever the config: at least a minute before it
        long limit = (long) STCConfigServer.CONFIG.BANKRUPTCY_LIMIT.getAsInt() * timeToMoney();
        initial = Math.max(0, Math.min(initial, limit - 60L * timeToMoney()));
        int speed = BankruptcyMath.scaledSpeed(STCConfigServer.CONFIG.BANKRUPTCY_SPEED.getAsInt(), factor);
        return new Terms((int) Math.min(Integer.MAX_VALUE, initial), speed);
    }

    public static boolean isPermanent(MinecraftServer server, UUID uuid) {
        return BankruptcyState.get(server).isPermanent(uuid);
    }

    /** The time of the player, negative when they are in debt */
    public static int netMoney(MinecraftServer server, UUID uuid, int balance) {
        return balance - BankruptcyState.get(server).getDebt(uuid);
    }

    /** Admin: puts the player in debt like a normal bankruptcy, or brings them back for good (final bankruptcy included) */
    public static void setBankrupt(MinecraftServer server, UUID uuid, boolean bankrupt) {
        BankruptcyState state = BankruptcyState.get(server);
        if (bankrupt) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            Terms terms = player != null ? terms(player) : new Terms(baseInitialDebt(), STCConfigServer.CONFIG.BANKRUPTCY_SPEED.getAsInt());
            state.setInitialDebt(uuid, terms.initialDebt());
            state.setDebt(uuid, terms.initialDebt());
        } else {
            state.setDebt(uuid, 0);
            state.setPermanent(uuid, false);
            state.clearTerms(uuid);
            // Brought back by an admin: the maluses are rolled back too, like a normal exit
            clearMaluses(server, uuid);
            SECONDS_BANKRUPT.remove(uuid);
        }
    }

    /** Shows a random ad to the player, bankrupt or not, once "Ad in X s" has counted down the given seconds */
    public static void showAd(ServerPlayer player, int countdown) {
        net.createmod.catnip.platform.CatnipServices.NETWORK.sendToClient(player,
                new com.github.timepsilon.packets.server.BankruptcyAdPacket(player.getRandom().nextInt(1000), countdown));
    }

    /** Admin: removes the permanent maluses of the player */
    public static void clearMaluses(MinecraftServer server, UUID uuid) {
        BankruptcyState.get(server).clearMaluses(uuid);
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player != null) applyMaluses(player);
    }

    /** The balance just reached 0: the player goes bankrupt and starts with a debt */
    public static void enter(ServerPlayer player) {
        BankruptcyState state = BankruptcyState.get(player.server);
        // The more they have played, the deeper they fall. The initial debt is decided now, the speed follows the config live
        Terms terms = terms(player);
        state.setInitialDebt(player.getUUID(), terms.initialDebt());
        state.setDebt(player.getUUID(), terms.initialDebt());
        PlayerOutHandler.setOut(player, true);
        player.sendSystemMessage(Component.translatable("bankruptcy.stonkstimecore.entered",
                com.github.timepsilon.utils.TimeUtils.secondsToTime(terms.initialDebt() / timeToMoney()), terms.speed())
                .withStyle(ChatFormatting.DARK_RED));
        Confiscation.confiscate(player);
    }

    /** The debt is paid back and the bank account is positive again */
    public static void exit(ServerPlayer player) {
        BankruptcyState state = BankruptcyState.get(player.server);
        state.setDebt(player.getUUID(), 0);
        state.clearTerms(player.getUUID());
        // Back in the black: the maluses of the bankruptcy are rolled back
        state.clearMaluses(player.getUUID());
        applyMaluses(player);
        SECONDS_BANKRUPT.remove(player.getUUID());
        PlayerOutHandler.setOut(player, false);
        player.sendSystemMessage(Component.translatable("bankruptcy.stonkstimecore.exited").withStyle(ChatFormatting.GREEN));
    }

    /** Runs every second for a bankrupt player */
    public static void tick(ServerPlayer player, BankAccount account) {
        showAdIfDue(player);
        // The low time hearts and the armor change all the time: the health malus follows them
        refreshHealthMalus(player);
        syncEffects(player);
        BankruptcyState state = BankruptcyState.get(player.server);
        UUID uuid = player.getUUID();
        int ttm = timeToMoney();
        int debt = state.getDebt(uuid);

        if (state.isPermanent(uuid)) { // Final bankruptcy: nothing moves anymore
            TimerHandler.sendOverlayPacket(player, -debt / ttm, -debt, true);
            return;
        }

        // Whatever the player earned pays the debt back first
        int repayment = BankruptcyMath.repayment(account.getBalance(), debt);
        if (repayment > 0) {
            account.deduct(repayment, false);
            debt -= repayment;
        }
        if (debt <= 0 && account.getBalance() > 0) {
            exit(player);
            return;
        }

        long limit = (long) STCConfigServer.CONFIG.BANKRUPTCY_LIMIT.getAsInt() * ttm;
        // Read from the config every second, so an admin can tune the multiplier live
        long grown = BankruptcyMath.growth(debt, ttm, terms(player).speed());
        boolean permanent = BankruptcyMath.isPermanent(grown, limit);
        if (permanent) grown = limit;
        grown = Math.min(grown, Integer.MAX_VALUE);
        state.setDebt(uuid, (int) grown);

        grantMaluses(player, state, grown);
        if (permanent) makePermanent(player, state);
        TimerHandler.sendOverlayPacket(player, (int) (-grown / ttm), (int) -grown, true);
    }

    private static void showAdIfDue(ServerPlayer player) {
        int interval = STCConfigServer.CONFIG.BANKRUPTCY_AD_INTERVAL.getAsInt();
        if (interval <= 0) return;
        int second = SECONDS_BANKRUPT.merge(player.getUUID(), 1, Integer::sum);
        if (second < FIRST_AD_DELAY || (second - FIRST_AD_DELAY) % interval != 0) return;
        showAd(player, AD_COUNTDOWN);
    }

    private static void makePermanent(ServerPlayer player, BankruptcyState state) {
        state.setPermanent(player.getUUID(), true);
        // Already out: only the client needs to know the bank is closed now, without announcing again that they ran out of time
        net.createmod.catnip.platform.CatnipServices.NETWORK.sendToClient(player, new com.github.timepsilon.packets.server.IsOutPacket(true, true));
        player.server.getPlayerList().broadcastSystemMessage(
                Component.translatable("bankruptcy.stonkstimecore.permanent", player.getDisplayName()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
    }

    private static void grantMaluses(ServerPlayer player, BankruptcyState state, long debt) {
        int ttm = timeToMoney();
        int level = BankruptcyMath.malusLevel(debt,
                state.getInitialDebt(player.getUUID(), baseInitialDebt()),
                (long) STCConfigServer.CONFIG.BANKRUPTCY_MALUS_STEP.getAsInt() * ttm);

        UUID uuid = player.getUUID();
        while (state.getMalusLevel(uuid) < level) {
            state.setMalusLevel(uuid, state.getMalusLevel(uuid) + 1);
            List<PermanentMalus> available = new ArrayList<>();
            for (PermanentMalus malus : PermanentMalus.values()) {
                if (state.getMaluses(uuid).getOrDefault(malus.name(), 0) < malus.maxStacks()) available.add(malus);
            }
            if (available.isEmpty()) return;

            PermanentMalus drawn = available.get(player.getRandom().nextInt(available.size()));
            int stacks = state.addMalus(uuid, drawn.name());
            applyMaluses(player);
            player.server.getPlayerList().broadcastSystemMessage(
                    Component.translatable("bankruptcy.stonkstimecore.malus", player.getDisplayName(),
                            // The malus stands out from the red sentence
                            Component.translatable(drawn.translationKey()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                            Component.literal(String.valueOf(stacks)).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.RED), false);
        }
    }

    /** Puts the permanent maluses of the player on their attributes */
    public static void applyMaluses(ServerPlayer player) {
        BankruptcyState state = BankruptcyState.get(player.server);
        for (PermanentMalus malus : PermanentMalus.values()) {
            AttributeInstance attribute = player.getAttribute(malus.attribute());
            if (attribute == null) continue;
            int stacks = state.getMaluses(player.getUUID()).getOrDefault(malus.name(), 0);
            if (stacks <= 0) attribute.removeModifier(malus.modifierId());
            else if (malus == PermanentMalus.FRAIL) applyHealthMalus(attribute, malus.modifier(stacks));
            else attribute.addOrReplacePermanentModifier(malus.modifier(stacks));
        }
        syncEffects(player);
    }

    /** Each malus shows as a potion effect, its level the number of times it was drawn. Put back if anything took it away */
    private static void syncEffects(ServerPlayer player) {
        java.util.Map<String, Integer> maluses = BankruptcyState.get(player.server).getMaluses(player.getUUID());
        for (PermanentMalus malus : PermanentMalus.values()) {
            var effect = com.github.timepsilon.mobeffect.ModMobEffects.MALUSES.get(malus);
            int stacks = Math.min(maluses.getOrDefault(malus.name(), 0), malus.maxStacks());
            var current = player.getEffect(effect);
            if (stacks <= 0) {
                if (current != null) player.removeEffect(effect);
            } else if (current == null || current.getAmplifier() != stacks - 1 || !current.isInfiniteDuration()) {
                if (current != null) player.removeEffect(effect);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect,
                        net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION, stacks - 1, true, false, true));
            }
        }
    }

    private static void refreshHealthMalus(ServerPlayer player) {
        int stacks = BankruptcyState.get(player.server).getMaluses(player.getUUID()).getOrDefault(PermanentMalus.FRAIL.name(), 0);
        AttributeInstance attribute = player.getAttribute(PermanentMalus.FRAIL.attribute());
        if (stacks > 0 && attribute != null) applyHealthMalus(attribute, PermanentMalus.FRAIL.modifier(stacks));
    }

    /** The max health malus never leaves less than one heart, whatever the low time hearts and the armor give or take */
    private static void applyHealthMalus(AttributeInstance attribute, AttributeModifier full) {
        AttributeModifier current = attribute.getModifier(full.id());
        double without = attribute.getValue() - (current == null ? 0 : current.amount());
        double amount = BankruptcyMath.healthMalus(full.amount(), without, MIN_MAX_HEALTH);
        if (current != null && current.amount() == amount) return; // nothing changed, no need to sync it again
        attribute.addOrReplacePermanentModifier(new AttributeModifier(full.id(), amount, full.operation()));
    }

    /** The grounded malus: an elytra flight stops at once. Runs on both sides so the client does not rubber-band */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (!player.isFallFlying()) return;
        AttributeInstance grounded = player.getAttribute(com.github.timepsilon.attributes.ModAttributes.GROUNDED);
        if (grounded != null && grounded.getValue() > 0) player.stopFallFlying();
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        migrateOldOut(player);
        applyMaluses(player);
    }

    /**
     * A player left "out" by the old system has no debt. They get a few seconds back, so they reach 0s again
     * and go bankrupt the new way: with a debt, the time running backwards and the inventory pawned.
     */
    private static void migrateOldOut(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!com.github.timepsilon.time.PlayerOutData.getPlayerOutData(player.server).isOut(uuid)) return;
        BankruptcyState state = BankruptcyState.get(player.server);
        if (state.getDebt(uuid) > 0 || state.isPermanent(uuid)) return; // already in the new system

        BankAccount account = dev.ithundxr.createnumismatics.Numismatics.BANK.getOrCreateAccount(uuid, BankAccount.Type.PLAYER);
        account.setBalance(MIGRATION_SECONDS * timeToMoney());
        PlayerOutHandler.setOut(player, false);
        Core.LOGGER.info("{} was out in the old bankruptcy system, {}s given back to enter the new one", player.getName().getString(), MIGRATION_SECONDS);
        player.sendSystemMessage(Component.translatable("bankruptcy.stonkstimecore.migrated", MIGRATION_SECONDS).withStyle(ChatFormatting.GOLD));
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) applyMaluses(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) applyMaluses(player);
    }
}
