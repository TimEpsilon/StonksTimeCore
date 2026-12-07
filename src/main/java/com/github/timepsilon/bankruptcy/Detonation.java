package com.github.timepsilon.bankruptcy;

import com.github.timepsilon.attributes.ModAttributes;
import com.github.timepsilon.config.STCConfigServer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The detonation malus: a bankrupt player who stands still too long explodes. The higher the level, the shorter the
 * fuse. The explosion hurts but breaks no block.
 */
public final class Detonation {

    /** Moving less than this from where the player stopped still counts as standing still */
    private static final double MOVE_THRESHOLD_SQR = 0.5 * 0.5;
    /** The last seconds of the fuse are announced to the player */
    private static final int WARNING_SECONDS = 5;
    private static final float POWER = 2.5f;
    /** An ad freezes the player behind its captcha: the fuse waits this long after one is sent */
    private static final int AD_GRACE_SECONDS = 60;

    private static final Map<UUID, Vec3> ANCHOR = new HashMap<>();
    private static final Map<UUID, Integer> STILL_SECONDS = new HashMap<>();
    private static final Map<UUID, Integer> GRACE = new HashMap<>();

    private Detonation() {}

    /** Runs every second for a bankrupt player */
    public static void tick(ServerPlayer player) {
        UUID uuid = player.getUUID();
        int level = level(player);
        if (level <= 0 || !player.isAlive() || player.isSpectator() || player.isCreative()) {
            reset(uuid);
            return;
        }

        Vec3 position = player.position();
        Vec3 anchor = ANCHOR.get(uuid);
        if (anchor == null || anchor.distanceToSqr(position) > MOVE_THRESHOLD_SQR) {
            ANCHOR.put(uuid, position);
            STILL_SECONDS.put(uuid, 0);
            return;
        }

        int grace = GRACE.getOrDefault(uuid, 0);
        if (grace > 0) {
            GRACE.put(uuid, grace - 1);
            return;
        }

        int still = STILL_SECONDS.merge(uuid, 1, Integer::sum);
        int fuse = BankruptcyMath.detonationFuse(STCConfigServer.CONFIG.BANKRUPTCY_DETONATION_DELAY.getAsInt(), level);
        int left = fuse - still;
        if (left > 0) {
            if (left <= WARNING_SECONDS) {
                player.displayClientMessage(Component.translatable("bankruptcy.stonkstimecore.detonation.warning", left)
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                player.level().playSound(null, player.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 0.6f, 1 + (WARNING_SECONDS - left) * 0.1f);
            }
            return;
        }

        STILL_SECONDS.put(uuid, 0);
        player.level().explode(null, player.getX(), player.getY(), player.getZ(), POWER, false, Level.ExplosionInteraction.NONE);
    }

    /** An ad was just sent: no explosion while the player fights its captcha */
    public static void adShown(ServerPlayer player, int countdown) {
        GRACE.put(player.getUUID(), countdown + AD_GRACE_SECONDS);
    }

    public static void reset(UUID uuid) {
        ANCHOR.remove(uuid);
        STILL_SECONDS.remove(uuid);
        GRACE.remove(uuid);
    }

    private static int level(ServerPlayer player) {
        AttributeInstance attribute = player.getAttribute(ModAttributes.DETONATION);
        return attribute == null ? 0 : (int) attribute.getValue();
    }
}
