package com.github.timepsilon.mobeffect;

import com.github.timepsilon.Core;
import com.github.timepsilon.mobeffect.effects.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.awt.*;

public class ModMobEffects {

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Core.MODID);

    public static final Holder<MobEffect> LIFE_LINK =
            MOB_EFFECTS.register(
                    "lifelink", () -> new LifeLinkEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#912323").getRGB()
                    )

            );

    public static final Holder<MobEffect> HOT_POTATO =
            MOB_EFFECTS.register(
                    "hot_potato", () -> new HotPotatoEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#fabc2a").getRGB()
                    )
            );

    public static final Holder<MobEffect> LUCKY_SCT =
            MOB_EFFECTS.register(
                    "lucky_sct", () -> new LuckySCTEffect(
                            MobEffectCategory.BENEFICIAL,
                            Color.decode("#3bde09").getRGB()
                    )
            );

    public static final Holder<MobEffect> TIMELESS =
            MOB_EFFECTS.register(
                    "timeless", () -> new TimelessEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#859ba1").getRGB()
                    )
            );

    public static final Holder<MobEffect> GROWTH_SPURT =
            MOB_EFFECTS.register(
                    "growth_spurt", () -> new GrowthSpurtEffect(
                            MobEffectCategory.NEUTRAL,
                            Color.decode("#d4d4d4").getRGB()
                    )
            );

    public static final Holder<MobEffect> SHRINKFLATION =
            MOB_EFFECTS.register(
                    "shrinkflation", () -> new ShrinkflationEffect(
                            MobEffectCategory.NEUTRAL,
                            Color.decode("#6e6e6e").getRGB()
                    )
            );

    public static final Holder<MobEffect> MIRROR =
            MOB_EFFECTS.register(
                    "mirror", () -> new MirrorEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#b6e3e0").getRGB()
                    )
            );

    public static final Holder<MobEffect> SHORT_HANDS =
            MOB_EFFECTS.register(
                    "short_hands", () -> new ShortHands(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#945712").getRGB()
                    )
            );

    public static final Holder<MobEffect> ULTRA_HARDCORE =
            MOB_EFFECTS.register(
                    "no_food_regen", () -> new UltraHardcoreEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#9c1d11").getRGB()
                    )
            );

    public static final Holder<MobEffect> UNLUCKY_SCT =
            MOB_EFFECTS.register(
                    "unlucky_sct", () -> new UnluckySCTEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#424d28").getRGB()
                    )
            );

    public static final Holder<MobEffect> NO_ELYTRA =
            MOB_EFFECTS.register(
                    "grounded", () -> new NoElytraEffect(
                            MobEffectCategory.HARMFUL,
                            Color.decode("#918c96").getRGB()
                    )
            );

}
