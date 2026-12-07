package com.github.timepsilon.client.gui.ad;

import com.github.timepsilon.items.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/**
 * Fake advertisement shown to bankrupt players every now and then. It cannot be closed during the first seconds.
 * The game keeps running behind it.
 */
public class AdScreen extends Screen {

    private record Ad(String key, int top, int bottom, int accent, Supplier<ItemStack> icon) {}

    public static final List<Ad> ADS = List.of(
            new Ad("loan", 0xFF0B3D91, 0xFF071A40, 0xFFFFD23F, () -> new ItemStack(Items.CLOCK)),
            new Ad("ticket", 0xFF7A1FA2, 0xFF2D0A3E, 0xFFFFC400, () -> new ItemStack(ModItems.GOLDEN_TICKET.get())),
            new Ad("coach", 0xFF0F7B3A, 0xFF05301A, 0xFFFFFFFF, () -> new ItemStack(Items.DIAMOND)),
            new Ad("insurance", 0xFFB71C1C, 0xFF3E0808, 0xFFFFFFFF, () -> new ItemStack(Items.SHIELD)),
            new Ad("gear", 0xFF263238, 0xFF0A0F12, 0xFF4DD0E1, () -> new ItemStack(ModItems.TIME_GEAR.get())),
            new Ad("soul", 0xFF4A148C, 0xFF000000, 0xFFFF5252, () -> new ItemStack(Items.TOTEM_OF_UNDYING)),
            new Ad("crypto", 0xFFF7931A, 0xFF5A3200, 0xFFFFFFFF, () -> new ItemStack(Items.AMETHYST_SHARD)),
            new Ad("dating", 0xFFE91E63, 0xFF4A0620, 0xFFFFE0EC, () -> new ItemStack(Items.POPPY)),
            new Ad("pawn", 0xFF3E2723, 0xFF140B08, 0xFFFFB74D, () -> new ItemStack(ModItems.VAULT.get())),
            new Ad("warranty", 0xFF00695C, 0xFF00251F, 0xFFB2FF59, () -> new ItemStack(Items.GOLDEN_APPLE)),
            new Ad("winner", 0xFFFF6F00, 0xFFB71C1C, 0xFFFFEB3B, () -> new ItemStack(Items.NETHER_STAR)),
            new Ad("vpn", 0xFF1B1464, 0xFF05031F, 0xFF00E5FF, () -> new ItemStack(Items.ENDER_EYE)),
            new Ad("trick", 0xFF212121, 0xFF000000, 0xFFFFEA00, () -> new ItemStack(Items.EMERALD))
    );

    private static final int WIDTH = 280;
    private static final int HEIGHT = 170;
    private static final int CLOSE_DELAY_TICKS = 3 * 20;

    private final Ad ad;
    private int age = 0;
    private boolean ctaClicked = false;
    /** The close button leads to a captcha, which must be solved to really close the ad */
    private AdCaptcha captcha = null;

    public AdScreen(int index) {
        super(Component.translatable("ad.stonkstimecore.tag"));
        this.ad = ADS.get(Math.floorMod(index, ADS.size()));
    }

    private String key(String part) {
        return "ad.stonkstimecore." + ad.key() + "." + part;
    }

    private boolean canClose() {
        return age >= CLOSE_DELAY_TICKS;
    }

    @Override
    public void tick() {
        age++;
        if (captcha != null) {
            captcha.tick();
            if (captcha.isSolved() && solvedAt < 0) solvedAt = age;
            if (solvedAt >= 0 && age - solvedAt >= 15) super.onClose(); // a short moment to see the check
        }
    }

    private int solvedAt = -1;

    /** Closing, through the close button or Escape, first asks for the captcha */
    @Override
    public void onClose() {
        if (!canClose()) return;
        if (captcha == null) captcha = AdCaptcha.random();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return canClose() && captcha == null;
    }

    private int left() { return (this.width - WIDTH) / 2; }
    private int top() { return (this.height - HEIGHT) / 2; }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0x99000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Font font = this.font;
        int x = left();
        int y = top();
        float time = age + partialTick;

        // Card: shadow, gradient, accent border
        g.fill(x - 2, y - 2, x + WIDTH + 12, y + HEIGHT + 12, 0x80000000);

        // The captcha takes the whole card: the ad is not drawn under it, its items would show through
        if (captcha != null) {
            AdFrame.render(g, x, y, WIDTH, HEIGHT, time);
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            captcha.render(g, font, x, y, WIDTH, HEIGHT, mouseX, mouseY);
            g.pose().popPose();
            return;
        }
        g.fillGradient(x, y, x + WIDTH, y + HEIGHT, ad.top(), ad.bottom());
        g.renderOutline(x, y, WIDTH, HEIGHT, ad.accent());
        g.renderOutline(x + 2, y + 2, WIDTH - 4, HEIGHT - 4, (ad.accent() & 0x00FFFFFF) | 0x60000000);

        // Diagonal shine passing over the card
        int shine = (int) ((time * 4) % (WIDTH + 120)) - 60;
        for (int i = 0; i < 18; i++) {
            int sx = x + shine + i;
            if (sx > x && sx < x + WIDTH) g.fill(sx, y + 1, sx + 1, y + HEIGHT - 1, 0x10FFFFFF);
        }

        // "Advertisement" tag
        Component tag = Component.translatable("ad.stonkstimecore.tag");
        g.fill(x + 6, y + 6, x + 10 + font.width(tag), y + 17, ad.accent());
        g.drawString(font, tag, x + 8, y + 8, 0xFF000000, false);

        // Title, twice as big
        Component title = Component.translatable(key("title"));
        g.pose().pushPose();
        float titleScale = Math.min(2.0f, (WIDTH - 20f) / Math.max(1, font.width(title)));
        g.pose().translate(x + WIDTH / 2f, y + 24, 0);
        g.pose().scale(titleScale, titleScale, 1);
        g.drawString(font, title, -font.width(title) / 2, 0, ad.accent(), true);
        g.pose().popPose();

        // Product, big and bobbing
        g.pose().pushPose();
        g.pose().translate(x + 22, y + 56 + Mth.sin(time * 0.15f) * 3, 0);
        g.pose().scale(3.5f, 3.5f, 1);
        g.renderItem(ad.icon().get(), 0, 0);
        g.pose().popPose();

        // Slogan
        List<FormattedCharSequence> lines = font.split(Component.translatable(key("slogan")), WIDTH - 100);
        int lineY = y + 58;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x + 88, lineY, 0xFFFFFFFF, true);
            lineY += font.lineHeight + 2;
        }

        // Tilted badge
        Component badge = Component.translatable(key("badge"));
        g.pose().pushPose();
        g.pose().translate(x + WIDTH - 34, y + 44, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(15 + Mth.sin(time * 0.2f) * 4));
        float pulse = 1 + Mth.sin(time * 0.3f) * 0.08f;
        g.pose().scale(pulse, pulse, 1);
        int bw = font.width(badge) + 10;
        g.fill(-bw / 2, -9, bw / 2, 9, 0xFFFF1744);
        g.renderOutline(-bw / 2, -9, bw, 18, 0xFFFFFFFF);
        g.drawString(font, badge, -font.width(badge) / 2, -4, 0xFFFFFFFF, true);
        g.pose().popPose();

        // Call to action, blinking
        Component cta = ctaClicked ? Component.translatable("ad.stonkstimecore.refused") : Component.translatable(key("cta"));
        int cw = font.width(cta) + 20;
        int cx = x + (WIDTH - cw) / 2;
        int cy = y + HEIGHT - 42;
        boolean hover = isOverCta(mouseX, mouseY);
        int ctaColor = ctaClicked ? 0xFF555555 : ((age / 8) % 2 == 0 || hover ? ad.accent() : 0xFFFFFFFF);
        g.fill(cx, cy, cx + cw, cy + 18, ctaColor);
        g.renderOutline(cx - 1, cy - 1, cw + 2, 20, 0xFF000000);
        g.drawString(font, cta, cx + 10, cy + 5, 0xFF000000, false);

        // Fine print, tiny
        g.pose().pushPose();
        g.pose().translate(x + 8, y + HEIGHT - 14, 0);
        g.pose().scale(0.5f, 0.5f, 1);
        g.drawString(font, Component.translatable(key("fine")), 0, 0, 0xB0FFFFFF, false);
        g.pose().popPose();

        // Steampunk frame, in the colours of the Time Gear
        AdFrame.render(g, x, y, WIDTH, HEIGHT, time);

        // Close button, or the countdown before it, over the corner gear
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        int closeX = x + WIDTH - 16;
        int closeY = y + 4;
        if (canClose()) {
            boolean hoverClose = isOverClose(mouseX, mouseY);
            g.fill(closeX, closeY, closeX + 12, closeY + 12, hoverClose ? 0xFFFFFFFF : 0x80000000);
            g.drawString(font, "x", closeX + 3, closeY + 1, hoverClose ? 0xFF000000 : 0xFFFFFFFF, false);
        } else {
            String seconds = String.valueOf((CLOSE_DELAY_TICKS - age + 19) / 20);
            g.drawString(font, seconds, closeX + 3, closeY + 2, 0xFFAAAAAA, false);
        }
        g.pose().popPose();
    }

    private boolean isOverClose(double mouseX, double mouseY) {
        int closeX = left() + WIDTH - 16;
        int closeY = top() + 4;
        return mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12;
    }

    private boolean isOverCta(double mouseX, double mouseY) {
        Component cta = ctaClicked ? Component.translatable("ad.stonkstimecore.refused") : Component.translatable(key("cta"));
        int cw = this.font.width(cta) + 20;
        int cx = left() + (WIDTH - cw) / 2;
        int cy = top() + HEIGHT - 42;
        return mouseX >= cx && mouseX < cx + cw && mouseY >= cy && mouseY < cy + 18;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (captcha != null) {
            captcha.release();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (captcha != null && !captcha.isSolved() && captcha.typed(character)) return true;
        return super.charTyped(character, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (captcha != null && !captcha.isSolved() && captcha.key(keyCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (captcha != null) {
            if (!captcha.isSolved()) captcha.click(mouseX, mouseY, left(), top(), WIDTH, HEIGHT);
            return true;
        }
        if (canClose() && isOverClose(mouseX, mouseY)) {
            onClose();
            return true;
        }
        if (!ctaClicked && isOverCta(mouseX, mouseY)) {
            ctaClicked = true;
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.playSound(SoundEvents.VILLAGER_NO, 1.0f, 1.0f);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
