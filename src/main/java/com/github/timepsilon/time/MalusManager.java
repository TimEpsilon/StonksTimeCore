package com.github.timepsilon.time;

import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.stonksevent.StonksEventType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public class MalusManager {

    private static final List<StonksEventType> MALUS_EVENTS = List.of(
            StonksEventType.SPAWN_MOB,
            StonksEventType.TELEPORT,
            StonksEventType.TIMELESS,
            StonksEventType.BOOST,
            StonksEventType.GROWTH_SPURT,
            StonksEventType.SHRINKFLATION,
            StonksEventType.MIRROR,
            StonksEventType.OOPS_ALL_ONES
    );

    public static void drawRandomMalus(ServerPlayer player) {
        float probability = 1f/ STCConfigServer.CONFIG.MALUS_AVERAGE_TIME.get();
        if (player.getRandom().nextFloat() > probability) return;

        // 70% chance of getting a bad effect, 30% to get a bad event
        if (player.getRandom().nextFloat() < 0.7f) {
            drawEffect(player);
        } else {
            StonksEventType.startGivenEvent(player, drawWeightedEvent());
        }
    }

    private static void drawEffect(ServerPlayer player) {
        // Keep only the effects that actually exist in this environment
        List<ResolvedMalus> available = new ArrayList<>();
        for (MalusEffect malus : MalusEffect.values()) {
            malus.resolve().ifPresent(holder -> available.add(new ResolvedMalus(malus, holder)));
        }
        if (available.isEmpty()) return;

        ResolvedMalus picked = available.get(player.getRandom().nextInt(available.size()));
        player.addEffect(new MobEffectInstance(
                picked.effect(), picked.malus().getDuration()*20, picked.malus().getLevel()));

        player.sendSystemMessage(
                Component.translatable("info.stonkstimecore.malus_effect",
                                picked.effect.value().getDisplayName())
                        .withColor(ChatFormatting.GRAY.getColor())
        );
    }

    private static StonksEventType drawWeightedEvent() {
        float total = 0;
        for (StonksEventType type : MALUS_EVENTS) total += type.getWeight();

        float sample = ThreadLocalRandom.current().nextFloat() * total;
        float cumulative = 0;
        for (StonksEventType type : MALUS_EVENTS) {
            cumulative += type.getWeight();
            if (cumulative >= sample) return type;
        }
        return MALUS_EVENTS.getLast();
    }

    private record ResolvedMalus(MalusEffect malus, Holder<MobEffect> effect) {}

    public enum MalusEffect {
        WITHER("minecraft:wither", 60, 0),
        POISON("minecraft:poison", 120, 1),
        SLOWNESS("minecraft:slowness", 300, 1),
        MINING_FATIGUE("minecraft:mining_fatigue", 300, 1),
        DARKNESS("minecraft:darkness", 60, 0),
        NAUSEA("minecraft:nausea", 300, 0),
        HUNGER("minecraft:hunger", 120, 2),
        WEAKNESS("minecraft:weakness", 300, 2),
        LEVITATION("minecraft:levitation", 30, 4),
        UNLUCK("minecraft:unluck", 900, 1),
        INFESTED("minecraft:infested", 300, 1),
        BLEEDING("apothic_attributes:bleeding", 120,0),
        GRIEVOUS("apothic_attributes:grievous", 180, 0),
        STUN("born_in_chaos_v1:stun", 10,0),
        TIPSY("brewinandchewin:tipsy", 90, 4),
        ELECTROCUTED("hazennstuff:electrocuted", 60, 0),
        ANTIGRAVITY("irons_spellbooks:antigravity", 90, 0),
        SLOWED("irons_spellbooks:slowed", 240, 3),
        REND("irons_spellbooks:rend", 300, 3),
        CONFUSION("relics:confusion", 180, 0),
        ULTRA_HARDCORE("stonkstimecore:no_food_regen",240,0),
        SHORT_HANDS("stonkstimecore:short_hands",120,1),
        UNLUCKY_SCT("stonkstimecore:unlucky_sct",300,4),
        ;


        private final ResourceLocation id;
        private final int duration;
        private final int level;

        MalusEffect(String id, int duration, int level) {
            this.id = ResourceLocation.parse(id);
            this.duration = duration;
            this.level = level;
        }

        public Optional<Holder.Reference<MobEffect>> resolve() {
            return BuiltInRegistries.MOB_EFFECT.getHolder(id);
        }

        public int getDuration() {
            return duration;
        }

        public int getLevel() {
            return level;
        }
    }

}
