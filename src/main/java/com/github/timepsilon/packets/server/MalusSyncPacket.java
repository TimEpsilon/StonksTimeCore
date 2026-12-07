package com.github.timepsilon.packets.server;

import com.github.timepsilon.client.gui.overlay.MalusOverlay;
import com.github.timepsilon.packets.ModPackets;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.Map;

/** The debt maluses of the player and their level, to show them on screen */
public record MalusSyncPacket(Map<String, Integer> maluses) implements ClientboundPacketPayload {

    public static final StreamCodec<ByteBuf, MalusSyncPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), MalusSyncPacket::maluses,
            MalusSyncPacket::new
    );

    @Override
    public PacketTypeProvider getTypeProvider() {
        return ModPackets.MALUS_SYNC;
    }

    @Override
    public void handle(LocalPlayer player) {
        MalusOverlay.setMaluses(maluses);
    }
}
