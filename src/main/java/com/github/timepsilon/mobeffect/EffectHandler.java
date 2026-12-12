package com.github.timepsilon.mobeffect;

import com.github.timepsilon.Core;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Core.MODID)
public class EffectHandler {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.isFallFlying() && player.hasEffect(ModMobEffects.NO_ELYTRA)) {
            player.stopFallFlying();
        }
    }


}
