package com.github.timepsilon.mixin;

import com.github.timepsilon.attributes.ModAttributes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The "no natural regeneration" bankruptcy malus: food no longer heals. Potions, spells... still do */
@Mixin(FoodData.class)
public class FoodDataMixin {

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
    private void stonkstimecore$noNaturalRegeneration(Player player, float amount) {
        AttributeInstance noRegen = player.getAttribute(ModAttributes.NO_REGEN);
        if (noRegen != null && noRegen.getValue() > 0) return;
        player.heal(amount);
    }
}
