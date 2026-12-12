package com.github.timepsilon.packets.server;

import com.github.timepsilon.client.gui.ad.AdCountdown;
import com.github.timepsilon.packets.ModPackets;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Shows a fake advertisement to a bankrupt player, after a short countdown and once no other screen is open */
public record BankruptcyAdPacket(int ad, int countdown) implements ClientboundPacketPayload {

    public static final StreamCodec<ByteBuf, BankruptcyAdPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BankruptcyAdPacket::ad,
            ByteBufCodecs.VAR_INT, BankruptcyAdPacket::countdown,
            BankruptcyAdPacket::new
    );

    @Override
    public PacketTypeProvider getTypeProvider() {
        return ModPackets.BANKRUPTCY_AD;
    }

    @Override
    public void handle(LocalPlayer player) {
        // "Ad in 2 s" above the timer first, then the ad itself
        AdCountdown.start(ad, countdown);
    }
}
