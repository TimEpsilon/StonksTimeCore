package com.github.timepsilon.packets.server;

import com.github.timepsilon.items.ModItems;
import com.github.timepsilon.packets.ModPackets;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.net.base.ClientboundPacketPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The debt of the player is paid: shows the Time Gear on the screen like the totem of undying does.
 */
public record DebtPaidPacket() implements ClientboundPacketPayload {

    public static final StreamCodec<ByteBuf, DebtPaidPacket> STREAM_CODEC = StreamCodec.unit(new DebtPaidPacket());

    @Override
    public PacketTypeProvider getTypeProvider() {
        return ModPackets.DEBT_PAID;
    }

    @Override
    public void handle(LocalPlayer player) {
        Minecraft.getInstance().gameRenderer.displayItemActivation(new ItemStack(ModItems.TIME_GEAR.get()));
    }
}
