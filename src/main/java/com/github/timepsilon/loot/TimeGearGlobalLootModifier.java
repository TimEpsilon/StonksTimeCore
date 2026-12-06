package com.github.timepsilon.loot;

import com.github.timepsilon.Core;
import com.github.timepsilon.entity.ModEntities;
import com.github.timepsilon.entity.custom.TimeGearEntity;
import com.github.timepsilon.items.ModItems;
import com.github.timepsilon.particle.ModParticles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.List;
import java.util.regex.Pattern;

public class TimeGearGlobalLootModifier extends LootModifier {

    public static TimeGearGlobalLootModifier INSTANCE;

    public static final MapCodec<TimeGearGlobalLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            LootModifier.codecStart(instance)
                    .and(Codec.FLOAT.fieldOf("probability").forGetter(TimeGearGlobalLootModifier::getProbability))
                    .and(Codec.list(Codec.STRING).fieldOf("whitelist").forGetter(TimeGearGlobalLootModifier::getWhitelist))
                    .and(Codec.list(Codec.STRING).fieldOf("blacklist").forGetter(TimeGearGlobalLootModifier::getBlacklist))
                    .apply(instance, TimeGearGlobalLootModifier::new)
    );

    private final float probability;
    private final List<String> whitelist;
    private final List<String> blacklist;
    private final List<Pattern> whitelistPatterns;
    private final List<Pattern> blacklistPatterns;

    protected TimeGearGlobalLootModifier(LootItemCondition[] conditionsIn, float probability, List<String> whitelist, List<String> blacklist) {
        super(conditionsIn);
        this.probability = probability;
        this.whitelist = whitelist;
        this.blacklist = blacklist;
        this.whitelistPatterns = whitelist.stream().map(Pattern::compile).toList();
        this.blacklistPatterns = blacklist.stream().map(Pattern::compile).toList();

        INSTANCE = this;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext lootContext) {
        String id = lootContext.getQueriedLootTableId().toString();
        Entity entity = lootContext.getParamOrNull(LootContextParams.THIS_ENTITY);

        // Only a player can find a time gear
        if (!(entity instanceof Player)) return generatedLoot;

        // Only if loot not on blacklist and in whitelist
        if (!canGenerate(id)) return generatedLoot;

        // Luck influences the result
        if (lootContext.getRandom().nextFloat() < probability * (1+lootContext.getLuck())) {

            Vec3 spawn = lootContext.getParamOrNull(LootContextParams.ORIGIN);
            ServerLevel level = lootContext.getLevel();
            Direction direction = entity.getDirection();

            TimeGearEntity timeGearEntity = ModEntities.TIME_GEAR.get().create(level);
            timeGearEntity.moveTo(spawn.x, spawn.y+1, spawn.z);
            timeGearEntity.setYRot(direction.toYRot());
            timeGearEntity.setYHeadRot(direction.toYRot());
            timeGearEntity.setYBodyRot(direction.toYRot());
            timeGearEntity.setPlayerUUID(entity.getUUID());
            level.addFreshEntity(timeGearEntity);

            level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 5.0f, 0.5F);
            level.sendParticles(ModParticles.TIME_PARTICLES.get(), spawn.x, spawn.y+1, spawn.z, 50, 0.3,0.3,0.3,3);

            Core.LOGGER.info("{} Has discovered a Time Gear at {} ({})", entity, spawn, id);

            for (ServerPlayer p : lootContext.getLevel().getServer().getPlayerList().getPlayers()) {
                // Global chat message
                p.sendSystemMessage(
                        Component.translatable("info.stonkstimecore.time_gear_found")
                                .withStyle(ChatFormatting.AQUA));
            }
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    public float getProbability() { return this.probability; }

    public List<String> getWhitelist() { return this.whitelist; }

    public List<String> getBlacklist() { return this.blacklist; }

    public boolean isBlacklisted(String id) {
        return blacklistPatterns.stream().anyMatch(p -> p.matcher(id).matches());
    }

    public boolean isWhitelisted(String id) {
        return whitelistPatterns.stream().anyMatch(p -> p.matcher(id).matches());
    }

    public boolean canGenerate(String id) {
        boolean blacklisted = isBlacklisted(id);
        boolean whitelisted = isWhitelisted(id);
        return (!blacklisted) & (whitelisted);
    }
}
