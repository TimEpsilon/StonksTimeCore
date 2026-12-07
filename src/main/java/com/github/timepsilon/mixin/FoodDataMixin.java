package com.github.timepsilon.mixin;

import com.github.timepsilon.attributes.ModAttributes;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The "no natural regeneration" bankruptcy malus: food no longer heals. Potions, spells... still do.
 * A condition rather than a redirect, so other mods changing this heal still work alongside it.
 */
@Mixin(FoodData.class)
public class FoodDataMixin {

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
    private boolean stonkstimecore$noNaturalRegeneration(Player player, float amount) {
        AttributeInstance noRegen = player.getAttribute(ModAttributes.NO_REGEN);
        return noRegen == null || noRegen.getValue() <= 0;
    }
}
