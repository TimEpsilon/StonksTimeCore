package com.github.timepsilon.packets.server;

import com.github.timepsilon.client.gui.ad.AdScreen;
import com.github.timepsilon.packets.ModPackets;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Shows a fake advertisement to a bankrupt player, unless another screen is already open */
public record BankruptcyAdPacket(int ad) implements ClientboundPacketPayload {

    public static final StreamCodec<ByteBuf, BankruptcyAdPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BankruptcyAdPacket::ad,
            BankruptcyAdPacket::new
    );

    @Override
    public PacketTypeProvider getTypeProvider() {
        return ModPackets.BANKRUPTCY_AD;
    }

    @Override
    public void handle(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen == null) minecraft.setScreen(new AdScreen(ad));
    }
}
