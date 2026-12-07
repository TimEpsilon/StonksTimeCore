package com.github.timepsilon.bankruptcy;

import com.github.timepsilon.Core;
import com.github.timepsilon.attributes.ModAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.function.Supplier;

/**
 * Maluses of the players who sink into debt. They last until the debt is paid back, or forever in a final bankruptcy. Each time one is drawn, its effect grows by one more step.
 * <p>The list is a first draft, meant to be refined.</p>
 */
public enum PermanentMalus {
    SLUGGISH(() -> Attributes.MOVEMENT_SPEED, -0.04, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 20),
    FRAIL(() -> Attributes.MAX_HEALTH, -2, AttributeModifier.Operation.ADD_VALUE, 8),
    FEEBLE(() -> Attributes.ATTACK_DAMAGE, -0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 16),
    SOFT_SKIN(() -> Attributes.ARMOR, -1, AttributeModifier.Operation.ADD_VALUE, 16),
    SLOW_HANDS(() -> Attributes.ATTACK_SPEED, -0.04, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 20),
    SHORT_ARMS(() -> Attributes.ENTITY_INTERACTION_RANGE, -0.15, AttributeModifier.Operation.ADD_VALUE, 15),
    BLUNT_HANDS(() -> Attributes.BLOCK_BREAK_SPEED, -0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 18),
    BAD_LUCK(() -> Attributes.LUCK, -1, AttributeModifier.Operation.ADD_VALUE, 10),
    /** Down to no jump at all */
    TIRED_LEGS(() -> Attributes.JUMP_STRENGTH, -0.04, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 25),
    BRITTLE_BONES(() -> Attributes.FALL_DAMAGE_MULTIPLIER, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 30),
    LEAKY_POCKETS(() -> ModAttributes.SCT_FACTOR, -0.02, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, 40),
    /** Pinned to the ground: no more flying with an elytra. A single level is enough */
    GROUNDED(() -> ModAttributes.GROUNDED, 1, AttributeModifier.Operation.ADD_VALUE, 1),
    /** Food no longer heals. A single level */
    NO_REGEN(() -> ModAttributes.NO_REGEN, 1, AttributeModifier.Operation.ADD_VALUE, 1);

    private final Supplier<Holder<Attribute>> attribute;
    private final double perStack;
    private final AttributeModifier.Operation operation;
    private final int maxStacks;
    private final ResourceLocation modifierId;

    PermanentMalus(Supplier<Holder<Attribute>> attribute, double perStack, AttributeModifier.Operation operation, int maxStacks) {
        this.attribute = attribute;
        this.perStack = perStack;
        this.operation = operation;
        this.maxStacks = maxStacks;
        this.modifierId = ResourceLocation.fromNamespaceAndPath(Core.MODID, "bankruptcy_malus/" + name().toLowerCase());
    }

    public Holder<Attribute> attribute() {
        return attribute.get();
    }

    public AttributeModifier modifier(int stacks) {
        return new AttributeModifier(modifierId, perStack * Math.min(stacks, maxStacks), operation);
    }

    public ResourceLocation modifierId() {
        return modifierId;
    }

    public int maxStacks() {
        return maxStacks;
    }

    /** How the malus changes its attribute at this level, to show it: "-12 %", "-2 ❤", "-0.45", or "" for an on/off malus */
    public String display(int stacks) {
        if (maxStacks <= 1) return "";
        double amount = perStack * Math.min(stacks, maxStacks);
        if (operation != AttributeModifier.Operation.ADD_VALUE) return String.format("%+d %%", Math.round(amount * 100));
        if (this == FRAIL) return number(amount / 2) + " ❤";
        return number(amount);
    }

    private static String number(double value) {
        String text = value == Math.rint(value) ? String.valueOf((long) value) : String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
        return value > 0 ? "+" + text : text;
    }

    public String shortKey() {
        return translationKey() + ".short";
    }

    public String statKey() {
        return translationKey() + ".stat";
    }

    public String translationKey() {
        return "bankruptcy.stonkstimecore.malus." + name().toLowerCase();
    }

    public static PermanentMalus byName(String name) {
        for (PermanentMalus malus : values()) if (malus.name().equals(name)) return malus;
        return null;
    }
}
