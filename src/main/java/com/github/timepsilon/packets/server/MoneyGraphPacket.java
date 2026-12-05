package com.github.timepsilon.packets.server;

import com.github.timepsilon.client.gui.overlay.MoneyGraphOverlay;
import com.github.timepsilon.database.MoneyGraphSeries;
import com.github.timepsilon.packets.ModPackets;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Balance history of the connected players, shown under the player list (tab).
 *
 * @param firstBucket   index of the first bucket of the graph, counted in buckets since the epoch
 * @param bucketSeconds width of a bucket, in seconds
 * @param bucketCount   number of buckets in the graph
 * @param series        one line per connected player
 */
public record MoneyGraphPacket(long firstBucket, int bucketSeconds, int bucketCount, List<MoneyGraphSeries> series) implements ClientboundPacketPayload {

    private static final StreamCodec<ByteBuf, MoneyGraphSeries> SERIES_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MoneyGraphSeries::name,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MoneyGraphSeries::buckets,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MoneyGraphSeries::money,
            MoneyGraphSeries::new
    );

    public static final StreamCodec<ByteBuf, MoneyGraphPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, MoneyGraphPacket::firstBucket,
            ByteBufCodecs.VAR_INT, MoneyGraphPacket::bucketSeconds,
            ByteBufCodecs.VAR_INT, MoneyGraphPacket::bucketCount,
            SERIES_CODEC.apply(ByteBufCodecs.list()), MoneyGraphPacket::series,
            MoneyGraphPacket::new
    );

    @Override
    public PacketTypeProvider getTypeProvider() {
        return ModPackets.MONEY_GRAPH;
    }

    @Override
    public void handle(LocalPlayer player) {
        MoneyGraphOverlay.instance.setGraph(this);
    }
}
