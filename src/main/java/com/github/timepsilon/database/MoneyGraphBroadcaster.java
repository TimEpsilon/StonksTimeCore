package com.github.timepsilon.database;

import com.github.timepsilon.Core;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.config.SqlStatsGate;
import com.github.timepsilon.database.dao.BankDao;
import com.github.timepsilon.packets.server.MoneyGraphPacket;
import com.github.timepsilon.utils.TimeCore;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Sends the balance history of the connected players to every client, for the graph of the player list.
 */
@EventBusSubscriber(modid = Core.MODID)
public final class MoneyGraphBroadcaster {

    /** Number of points of each line of the graph */
    private static final int BUCKET_COUNT = 240;
    private static final int BROADCAST_INTERVAL_TICKS = 10 * 20;

    private MoneyGraphBroadcaster() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % BROADCAST_INTERVAL_TICKS != 0) return;
        broadcast(event.getServer());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) broadcast(player.server);
    }

    /** @return the width of a bucket, so that {@link #BUCKET_COUNT} buckets cover the window */
    static int bucketSeconds(int windowMinutes) {
        return Math.max(1, windowMinutes * 60 / BUCKET_COUNT);
    }

    public static void broadcast(MinecraftServer server) {
        if (!SqlStatsGate.isEnabled()) return;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;

        int bucketSeconds = bucketSeconds(STCConfigServer.CONFIG.MONEY_GRAPH_WINDOW_MINUTES.getAsInt());
        Instant now = TimeCore.getCurrentInstant();
        long lastBucket = now.getEpochSecond() / bucketSeconds;
        long firstBucket = lastBucket - BUCKET_COUNT + 1;

        List<BankDao.BucketedBalance> history = MoneyDatabase.getDatabase()
                .fetchBucketedBalanceHistory(Instant.ofEpochSecond(firstBucket * bucketSeconds), bucketSeconds);

        Set<UUID> connected = players.stream().map(ServerPlayer::getUUID).collect(Collectors.toSet());
        MoneyGraphPacket packet = new MoneyGraphPacket(firstBucket, bucketSeconds, BUCKET_COUNT,
                MoneyGraphSeries.fromHistory(history, connected, firstBucket, BUCKET_COUNT));
        for (ServerPlayer player : players) {
            CatnipServices.NETWORK.sendToClient(player, packet);
        }
    }

}
