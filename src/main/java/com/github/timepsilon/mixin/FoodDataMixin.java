package com.github.timepsilon.mixin;

import com.github.timepsilon.mobeffect.ModMobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FoodData.class)
public class FoodDataMixin {

    // prevents natural healing when the effect is active
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"
            )
    )
    private void yourmod$blockNaturalHeal(Player player, float amount) {
        if (player.hasEffect(ModMobEffects.ULTRA_HARDCORE)) {
            return;
        }
        player.heal(amount);
    }
}
