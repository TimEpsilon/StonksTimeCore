package com.github.timepsilon.mobeffect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;

/**
 * Shows a bankruptcy malus as a potion effect, with its icon. The attribute itself is changed by the BankruptcyManager,
 * so this effect does nothing on its own, and neither milk nor a totem takes it away.
 */
public class MalusEffect extends MobEffect {

    public MalusEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }

    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
        // no cure: the malus lasts until the debt is paid back
    }
}
