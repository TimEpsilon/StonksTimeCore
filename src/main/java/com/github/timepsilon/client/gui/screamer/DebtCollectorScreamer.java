package com.github.timepsilon.client.gui.screamer;

import com.github.timepsilon.Core;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The face of the Debt Collector, all over the screen, shaking, with a scream: shown to the player it just caught,
 * right before they die. Drawn above the HUD, and above any open screen.
 */
@EventBusSubscriber(modid = Core.MODID, value = Dist.CLIENT)
public final class DebtCollectorScreamer implements LayeredDraw.Layer {

    public static final DebtCollectorScreamer INSTANCE = new DebtCollectorScreamer();

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Core.MODID, "textures/entities/debt_collector.png");
    /** Long enough to be seen, short enough to stay a jump scare */
    public static final int DURATION = 32;

    private static int ticksLeft = 0;
    private static final RandomSource RANDOM = RandomSource.create();

    private DebtCollectorScreamer() {}

    public static void start() {
        ticksLeft = DURATION;
        Minecraft minecraft = Minecraft.getInstance();
        // Several sounds at once, low pitched: a scream more than a sound effect
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENDERMAN_SCREAM, 0.5f, 1.0f));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENDERMAN_SCREAM, 0.7f, 1.0f));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GHAST_HURT, 0.5f, 1.0f));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_ROAR, 0.8f, 1.0f));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f, 1.0f));
    }

    public static boolean isActive() {
        return ticksLeft > 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (ticksLeft > 0) ticksLeft--;
        if (Minecraft.getInstance().player == null) ticksLeft = 0;
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker deltaTracker) {
        if (Minecraft.getInstance().screen == null) draw(g, deltaTracker.getGameTimeDeltaPartialTick(true));
    }

    /** Over any screen too (an ad, the inventory, the death screen) */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().translate(0, 0, 1000);
        draw(event.getGuiGraphics(), event.getPartialTick());
        event.getGuiGraphics().pose().popPose();
    }

    private static void draw(GuiGraphics g, float partialTick) {
        if (ticksLeft <= 0) return;
        int width = g.guiWidth();
        int height = g.guiHeight();
        float age = DURATION - ticksLeft + partialTick;

        // Black, with a red flash at the start
        g.fill(0, 0, width, height, 0xFF000000);
        if (age < 4) g.fill(0, 0, width, height, 0xC0B00000);

        // The face rushes in: from 60% to 130% of the screen height in a few ticks, then it shakes
        float grow = Math.min(1, age / 5f);
        int size = (int) (height * (0.6f + 0.7f * grow));
        int shake = Math.max(2, size / 25);
        int x = (width - size) / 2 + RANDOM.nextInt(shake * 2 + 1) - shake;
        int y = (height - size) / 2 + RANDOM.nextInt(shake * 2 + 1) - shake;

        // Head front (8,8) and its hat layer (40,8), 8x8 pixels each on the 64x64 skin
        g.blit(TEXTURE, x, y, size, size, 8, 8, 8, 8, 64, 64);
        g.blit(TEXTURE, x, y, size, size, 40, 8, 8, 8, 64, 64);

        // Flicker: some frames are almost black, some red
        int flicker = RANDOM.nextInt(10);
        if (flicker == 0) g.fill(0, 0, width, height, 0xD0000000);
        else if (flicker == 1) g.fill(0, 0, width, height, 0x60FF0000);
        // Fades out on the last ticks
        if (ticksLeft < 6) g.fill(0, 0, width, height, ((int) ((6 - ticksLeft) / 6f * 255) << 24));
    }
}
