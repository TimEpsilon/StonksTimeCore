package com.github.timepsilon.packets.server;

import com.github.timepsilon.client.gui.screamer.DebtCollectorScreamer;
import com.github.timepsilon.packets.ModPackets;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.StreamCodec;

/** The Debt Collector just caught the player: its face, full screen */
public record DebtCollectorScreamerPacket() implements ClientboundPacketPayload {

    public static final StreamCodec<ByteBuf, DebtCollectorScreamerPacket> STREAM_CODEC = StreamCodec.unit(new DebtCollectorScreamerPacket());

    @Override
    public PacketTypeProvider getTypeProvider() {
        return ModPackets.DEBT_COLLECTOR_SCREAMER;
    }

    @Override
    public void handle(LocalPlayer player) {
        DebtCollectorScreamer.start();
    }
}
