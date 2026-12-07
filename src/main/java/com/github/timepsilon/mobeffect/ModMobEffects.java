package com.github.timepsilon.mobeffect;

import com.github.timepsilon.Core;
import com.github.timepsilon.attributes.ModAttributes;
import com.github.timepsilon.stonksevent.growthspurt.GrowthSpurtEffect;
import com.github.timepsilon.stonksevent.hotpotato.HotPotatoEffect;
import com.github.timepsilon.stonksevent.lifelink.LifeLinkEffect;
import com.github.timepsilon.stonksevent.luckysct.LuckySCTEffect;
import com.github.timepsilon.stonksevent.mirror.MirrorEffect;
import com.github.timepsilon.stonksevent.shrinkflation.ShrinkflationEffect;
import com.github.timepsilon.stonksevent.timeless.TimelessEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
                    ).addAttributeModifier(
                            ModAttributes.SCT_FACTOR,
                            ResourceLocation.fromNamespaceAndPath(Core.MODID, "effect.lucky_sct"),
                            0.5,
                            AttributeModifier.Operation.ADD_VALUE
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

    /** One effect per bankruptcy malus, only to show it with its icon */
    public static final java.util.Map<com.github.timepsilon.bankruptcy.PermanentMalus, Holder<MobEffect>> MALUSES = new java.util.EnumMap<>(com.github.timepsilon.bankruptcy.PermanentMalus.class);

    static {
        java.util.Map<String, String> colors = java.util.Map.ofEntries(
                java.util.Map.entry("SLUGGISH", "#5a6c81"),
                java.util.Map.entry("FEEBLE", "#6b4a3a"),
                java.util.Map.entry("SOFT_SKIN", "#c98f7a"),
                java.util.Map.entry("SLOW_HANDS", "#7a6a9b"),
                java.util.Map.entry("SHORT_ARMS", "#9b8a5a"),
                java.util.Map.entry("BLUNT_HANDS", "#5f5f5f"),
                java.util.Map.entry("BAD_LUCK", "#3d5c2f"),
                java.util.Map.entry("TIRED_LEGS", "#4f6e8a"),
                java.util.Map.entry("BRITTLE_BONES", "#d8d2b8"),
                java.util.Map.entry("LEAKY_POCKETS", "#c9a227"),
                java.util.Map.entry("DETONATION", "#e04a1a"),
                java.util.Map.entry("GROUNDED", "#6b4f2a"),
                java.util.Map.entry("NO_REGEN", "#a33a5a")
        );
        for (com.github.timepsilon.bankruptcy.PermanentMalus malus : com.github.timepsilon.bankruptcy.PermanentMalus.values()) {
            int color = Color.decode(colors.get(malus.name())).getRGB();
            MALUSES.put(malus, MOB_EFFECTS.register("malus_" + malus.name().toLowerCase(), () -> new MalusEffect(color)));
        }
    }

}
