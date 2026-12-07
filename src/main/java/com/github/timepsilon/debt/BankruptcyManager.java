package com.github.timepsilon.debt;

import com.github.timepsilon.Core;
import com.github.timepsilon.attributes.ModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Permanent SCT transaction penalty of the players who paid their debt: -10% for each bankruptcy.
 */
@EventBusSubscriber(modid = Core.MODID)
public final class BankruptcyManager {

    public static final ResourceLocation SCT_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(Core.MODID, "bankruptcy_sct");

    private BankruptcyManager() {}

    public static int getCount(ServerPlayer player) {
        return BankruptcyData.get(player.server).getCount(player.getUUID());
    }

    /** Stores the new count and updates the SCT penalty of the player, if they are online */
    public static void setCount(net.minecraft.server.MinecraftServer server, java.util.UUID uuid, int count) {
        BankruptcyData.get(server).setCount(uuid, count);
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player != null) applySctModifier(player);
    }

    public static void applySctModifier(ServerPlayer player) {
        AttributeInstance attribute = player.getAttribute(ModAttributes.SCT_FACTOR);
        if (attribute == null) return;

        double amount = DebtMath.sctModifier(getCount(player));
        if (amount == 0) {
            attribute.removeModifier(SCT_MODIFIER_ID);
            return;
        }
        // Relative to the base value, so the penalty does not depend on the other modifiers
        attribute.addOrReplacePermanentModifier(new AttributeModifier(SCT_MODIFIER_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) applySctModifier(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) applySctModifier(player);
    }

    @SubscribeEvent
    public static void onClone(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) applySctModifier(player);
    }
}
