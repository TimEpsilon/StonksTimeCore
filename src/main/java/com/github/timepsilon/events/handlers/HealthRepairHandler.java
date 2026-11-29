package com.github.timepsilon.events.handlers;

import com.github.timepsilon.Core;
import com.github.timepsilon.utils.HealthUtils;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Repairs players saved with a NaN health or absorption, who could not die anymore. */
@EventBusSubscriber(modid = Core.MODID)
public class HealthRepairHandler {

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();

        if (Float.isNaN(player.getAbsorptionAmount())) {
            Core.LOGGER.warn("Repairing NaN absorption of {}", player.getGameProfile().getName());
            player.setAbsorptionAmount(HealthUtils.replaceNaN(player.getAbsorptionAmount(), 0));
        }
        if (Float.isNaN(player.getHealth())) {
            Core.LOGGER.warn("Repairing NaN health of {}", player.getGameProfile().getName());
            player.setHealth(HealthUtils.replaceNaN(player.getHealth(), player.getMaxHealth()));
        }
    }
}
