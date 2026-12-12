package com.github.timepsilon.items.custom;

import com.github.timepsilon.sounds.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Teru teru bozu: the little paper doll hung to wish for good weather.
 * Right click to clear the rain or the snow, then the doll rests for 5 minutes.
 */
public class TeruTeruBozuItem extends Item {

    public static final int COOLDOWN_TICKS = 5 * 60 * 20;
    /** Same range as the vanilla /weather clear command */
    private static final int MIN_CLEAR_TICKS = 12_000;
    private static final int MAX_CLEAR_TICKS = 180_000;

    public TeruTeruBozuItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isRaining()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stonkstimecore.teru_teru_bozu.already_clear")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (level instanceof ServerLevel serverLevel) {
            int clearTicks = Mth.randomBetweenInclusive(serverLevel.random, MIN_CLEAR_TICKS, MAX_CLEAR_TICKS);
            serverLevel.setWeatherParameters(clearTicks, 0, false, false);
            playEffect(serverLevel, player);
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("item.stonkstimecore.teru_teru_bozu.cleared", player.getDisplayName())
                            .withStyle(ChatFormatting.GOLD), false);
        }

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** A spiral of light rising around the player, clouds blown away and a burst of sunshine overhead */
    private static void playEffect(ServerLevel level, Player player) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        // Rising spiral of white light, like the doll's cloth fluttering
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI / 8;
            double radius = 1.2 - i * 0.015;
            level.sendParticles(ParticleTypes.END_ROD,
                    x + Math.cos(angle) * radius, y + i * 0.08, z + Math.sin(angle) * radius,
                    1, 0, 0.02, 0, 0.01);
        }
        // Rain clouds pushed away
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI * 2 / 24;
            level.sendParticles(ParticleTypes.CLOUD,
                    x + Math.cos(angle) * 0.6, y + 2.6, z + Math.sin(angle) * 0.6,
                    0, Math.cos(angle), 0.05, Math.sin(angle), 0.25);
        }
        // Sunshine overhead
        level.sendParticles(ParticleTypes.WAX_OFF, x, y + 3.2, z, 30, 0.8, 0.3, 0.8, 0.05);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1, z, 12, 0.6, 0.6, 0.6, 0);

        level.playSound(null, x, y, z, ModSounds.TERU_TERU_BOZU_USE.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
