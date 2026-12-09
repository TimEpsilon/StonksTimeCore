package com.github.timepsilon.mobeffect.effects;

import com.github.timepsilon.Core;
import com.github.timepsilon.attributes.ModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

public class UnluckySCTEffect extends MobEffect {

    public static final ResourceLocation UNLUCKY_SCT = ResourceLocation.fromNamespaceAndPath(Core.MODID, "effect.unlucky_sct");

    public UnluckySCTEffect(MobEffectCategory category, int color) {
        super(category, color);
        this.addAttributeModifier(
                ModAttributes.SCT_FACTOR,
                UNLUCKY_SCT,
                -0.1,
                AttributeModifier.Operation.ADD_VALUE
        );
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        return livingEntity instanceof Player p;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }


}
