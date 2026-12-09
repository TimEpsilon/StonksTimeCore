package com.github.timepsilon.mobeffect.effects;

import com.github.timepsilon.Core;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class ShortHands extends MobEffect {

    public static final ResourceLocation BLOCK_REDUCTION = ResourceLocation.fromNamespaceAndPath(Core.MODID, "short_hands.block");
    public static final ResourceLocation ENTITY_REDUCTION = ResourceLocation.fromNamespaceAndPath(Core.MODID, "short_hands.entity");

    public ShortHands(MobEffectCategory category, int color) {
        super(category, color);

        this.addAttributeModifier(
                Attributes.BLOCK_INTERACTION_RANGE,
                BLOCK_REDUCTION,
                -0.2,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
        this.addAttributeModifier(
                Attributes.ENTITY_INTERACTION_RANGE,
                ENTITY_REDUCTION,
                -0.2,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }

}
