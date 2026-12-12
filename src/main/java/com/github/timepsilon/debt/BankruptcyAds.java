package com.github.timepsilon.debt;

import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.packets.server.BankruptcyAdPacket;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fake ads shown to bankrupt players: the first one {@link AdSchedule#FIRST_AD_DELAY} seconds after going bankrupt
 * (or after logging in while bankrupt), then every {@code bankruptcyAdInterval} seconds.
 * <p>
 * The ad itself lives on the client ({@code AdCountdown}, {@code AdScreen}): the server only says when.
 */
public final class BankruptcyAds {

    /** Seconds of "Ad in X s" above the timer before an ad shows up */
    public static final int AD_COUNTDOWN = AdSchedule.AD_COUNTDOWN;

    /** Seconds each online player has spent bankrupt, counted by {@link #tick} */
    private static final Map<UUID, Integer> SECONDS_OUT = new HashMap<>();

    private BankruptcyAds() {}

    /** Called every second for a bankrupt player */
    public static void tick(ServerPlayer player) {
        int second = SECONDS_OUT.merge(player.getUUID(), 1, Integer::sum);
        if (AdSchedule.isDue(second, STCConfigServer.CONFIG.BANKRUPTCY_AD_INTERVAL.getAsInt())) {
            showAd(player, AD_COUNTDOWN);
        }
    }

    /** The player is no longer bankrupt, or left: the next bankruptcy starts the count again */
    public static void forget(UUID uuid) {
        SECONDS_OUT.remove(uuid);
    }

    /** Shows a random ad to the player, bankrupt or not, once "Ad in X s" has counted down the given seconds */
    public static void showAd(ServerPlayer player, int countdown) {
        CatnipServices.NETWORK.sendToClient(player, new BankruptcyAdPacket(player.getRandom().nextInt(1000), countdown));
    }
}
