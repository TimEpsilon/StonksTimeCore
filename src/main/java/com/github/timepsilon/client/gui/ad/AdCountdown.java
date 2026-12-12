package com.github.timepsilon.client.gui.ad;

import com.github.timepsilon.Core;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * "Ad in X s", shown above the timer right before an ad, with a skip button that never works:
 * clicking during the countdown only tells the player they cannot skip.
 */
@EventBusSubscriber(modid = Core.MODID, value = Dist.CLIENT)
public final class AdCountdown {

    private static final int DENIED_TICKS = 12;

    private static int pendingAd = -1;
    private static int ticksLeft = 0;
    private static int deniedTicks = 0;
    private static int age = 0;

    private AdCountdown() {}

    /** An ad is coming: the countdown of the given seconds starts, unless one is already running */
    public static void start(int ad, int seconds) {
        if (pendingAd >= 0 || Minecraft.getInstance().screen instanceof AdScreen) return;
        pendingAd = ad;
        ticksLeft = Math.max(0, seconds) * 20;
        deniedTicks = 0;
    }

    public static boolean isRunning() {
        return pendingAd >= 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            pendingAd = -1;
            return;
        }
        if (pendingAd < 0) return;
        age++;
        if (deniedTicks > 0) deniedTicks--;
        if (ticksLeft > 0) ticksLeft--;
        // The ad waits for the player to close what they have open
        if (ticksLeft == 0 && minecraft.screen == null) {
            minecraft.setScreen(new AdScreen(pendingAd));
            pendingAd = -1;
        }
    }

    /** Attacking, using or picking during the countdown is the player trying to skip: it does not work */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (pendingAd < 0) return;
        if (deniedTicks == 0 && Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 1, 0.5f);
        }
        deniedTicks = DENIED_TICKS;
    }

    /** Drawn by the timer overlay, its bottom right corner at right, bottom */
    public static void render(GuiGraphics g, Font font, int right, int bottom) {
        if (pendingAd < 0 || ticksLeft == 0) return;
        int seconds = Math.max(1, (ticksLeft + 19) / 20);
        Component text = Component.translatable("ad.stonkstimecore.countdown", seconds);
        Component skip = Component.translatable(deniedTicks > 0 ? "ad.stonkstimecore.skip_denied" : "ad.stonkstimecore.skip");

        int skipW = font.width(skip) + 10;
        int textW = font.width(text) + 8;
        int h = 14;
        int shake = deniedTicks > 0 ? (int) (Mth.sin(deniedTicks * 2.5f) * 2) : 0;

        int skipX = right - skipW + shake;
        int textX = skipX - textW - 2;
        int y = bottom - h;

        // "Ad in 2 s" tag, then the skip button, grey because it is disabled
        g.fill(textX, y, textX + textW, y + h, 0xC0000000);
        g.drawString(font, text, textX + 4, y + 3, (age / 5) % 2 == 0 ? 0xFFFFD23F : 0xFFFFFFFF, true);
        g.fill(skipX, y, skipX + skipW, y + h, deniedTicks > 0 ? 0xE0B71C1C : 0xC0505050);
        g.renderOutline(skipX, y, skipW, h, 0xFFAAAAAA);
        g.drawString(font, skip, skipX + 5, y + 3, deniedTicks > 0 ? 0xFFFFFFFF : 0xFFBBBBBB, true);
    }
}
