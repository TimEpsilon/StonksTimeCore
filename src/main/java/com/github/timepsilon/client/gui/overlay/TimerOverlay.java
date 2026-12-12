package com.github.timepsilon.client.gui.overlay;

import com.github.timepsilon.client.gui.ad.AdCountdown;
import com.github.timepsilon.config.STCConfigServer;
import com.github.timepsilon.mobeffect.ModMobEffects;
import com.github.timepsilon.utils.TimeUtils;
import dev.ithundxr.createnumismatics.content.backend.Coin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.TimeUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.awt.*;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class TimerOverlay implements LayeredDraw.Layer {
    public static final TimerOverlay instance = new TimerOverlay();

    private static final int ROW_HEIGHT = 24;
    private static final int ROW_SPACING = -5;
    private static final int EDGE_MARGIN = 3;
    private static final int ICON_SIZE = 16;
    private static final int ICON_PADDING = 4;
    private static final int TEXT_PADDING = 1;
    private static final int INFO_TIME = 20 * 3;
    private static final HashMap<String, Long> timeInfo = new HashMap<>();

    private int seconds = 0;
    private int money = 0;
    private boolean isOut = false;
    private int graceSeconds = 0;

    private static final ItemStack TIME_ICON = new ItemStack(Items.CLOCK);
    private static final ItemStack MONEY_ICON = Coin.SUN.asStack();
    private static final int DEBT_COLOR = Color.decode("#ad0712").getRGB();
    private static final int GRACE_COLOR = Color.decode("#972aa3").getRGB();
    private static final int GRACE_ICON_SIZE = 18;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        if (minecraft.options.hideGui || minecraft.player.isSpectator()) return; // Hide timer if F1 or spectator

        int width = guiGraphics.guiWidth();
        int height = guiGraphics.guiHeight();

        String timeText = TimeUtils.secondsToTime(seconds);
        String moneyText = TimeUtils.formatMoney(money);
        int timeColor = getColor();
        int moneyColor = Color.WHITE.getRGB();
        Font font = minecraft.font;
        boolean showGrace = graceSeconds > 0 && !isOut;
        String graceText = showGrace ? TimeUtils.secondsToTime(graceSeconds) : "";

        if (isOut) {
            // Bankrupt : debt in red and negative
            timeText = negative(timeText, seconds);
            moneyText = negative(moneyText, seconds);
            timeColor = DEBT_COLOR;
            moneyColor = DEBT_COLOR;
        }

        int panelWidth = computePanelWidth(font, timeText, moneyText, graceText);
        int panelX = width - EDGE_MARGIN - panelWidth;
        int moneyRowY = height - EDGE_MARGIN - ROW_HEIGHT;
        int timeRowY = moneyRowY - ROW_SPACING - ROW_HEIGHT;
        int graceRowY = timeRowY - ROW_SPACING - ROW_HEIGHT;


        if (showGrace) drawGraceRow(guiGraphics, minecraft, panelX, graceRowY, graceText);

        drawStatusRow(guiGraphics, minecraft, panelX, timeRowY, TIME_ICON, timeText, timeColor);
        drawStatusRow(guiGraphics, minecraft, panelX, moneyRowY, MONEY_ICON, moneyText, moneyColor);

        int topRowY = showGrace ? graceRowY : timeRowY;
        // "Ad in 10 s", right above the top row
        AdCountdown.render(guiGraphics, font, width - EDGE_MARGIN, topRowY - ROW_SPACING);
        if (!timeInfo.isEmpty()) manageNotifications(guiGraphics, height, topRowY, panelWidth, font, minecraft);
    }

    private static int computePanelWidth(Font font, String timeText, String moneyText, String graceText) {
        int contentWidth = Math.max(font.width(timeText), Math.max(font.width(moneyText), font.width(graceText)));
        return ROW_HEIGHT + TEXT_PADDING + contentWidth + TEXT_PADDING;
    }

    private static String negative(String text, int value) {
        return value > 0 ? "-" + text : text;
    }

    public void setSeconds(int seconds) {
        this.seconds = seconds;
    }

    public int getMoney() {
        return money;
    }

    public void setMoney(int money) {
        this.money = money;
    }

    public void setOut(boolean isOut) {
        this.isOut = isOut;
    }

    public boolean isOut() {
        return this.isOut;
    }

    public void addInfo(String info) {
        timeInfo.put(info, Minecraft.getInstance().level.getGameTime());
    }

    private void manageNotifications(GuiGraphics guiGraphics, int screenHeight, int timeRowY, int panelWidth, Font font, Minecraft minecraft) {
        Iterator<Map.Entry<String,Long>> iterator = timeInfo.entrySet().iterator();
        Level level = minecraft.level;
        while (iterator.hasNext()) {
            Map.Entry<String,Long> entry = iterator.next();
            long currentDeltaTime = level.getGameTime() - entry.getValue();
            if (currentDeltaTime > INFO_TIME) {
                iterator.remove();
                break;
            }

            float progress = (float) currentDeltaTime / INFO_TIME;
            String text = entry.getKey();
            int rowWidth = Math.max(panelWidth, font.width(text) + ROW_HEIGHT + TEXT_PADDING * 2);
            int rowX = guiGraphics.guiWidth() - EDGE_MARGIN - rowWidth;

            float startY = (float) timeRowY / screenHeight - 0.06f;
            float endY = startY - 0.1f;
            float relativeY = interpolateCubic(progress, startY, endY - startY);
            int notifyY = (int) (screenHeight * relativeY);

            drawNotificationRow(guiGraphics, minecraft, rowX, notifyY, rowWidth, text, getTransparentWhite(progress));

        }
    }

    private void drawGraceRow(GuiGraphics guiGraphics, Minecraft minecraft, int x, int y, String text) {
        TextureAtlasSprite sprite = minecraft.getMobEffectTextures().get(ModMobEffects.UNLUCKY_SCT);
        int iconX = x + ICON_PADDING - 1;
        int iconY = y + (ROW_HEIGHT - GRACE_ICON_SIZE) / 2;
        guiGraphics.blit(iconX, iconY, 0, GRACE_ICON_SIZE, GRACE_ICON_SIZE, sprite);

        int textX = x + ROW_HEIGHT + TEXT_PADDING;
        int textY = y + (ROW_HEIGHT - minecraft.font.lineHeight) / 2;
        guiGraphics.drawString(minecraft.font, text, textX, textY, GRACE_COLOR, true);
    }

    private static void drawNotificationRow(GuiGraphics guiGraphics, Minecraft minecraft, int x, int y, int width,
                                            String text, int textColor) {
        int textX = x + TEXT_PADDING;
        int textY = y + (ROW_HEIGHT - minecraft.font.lineHeight) / 2;
        guiGraphics.drawString(minecraft.font, text, textX, textY, textColor, true);
    }

    private static void drawStatusRow(GuiGraphics guiGraphics, Minecraft minecraft, int x, int y, ItemStack itemIcon, String text, int textColor) {

        int textX = x + ROW_HEIGHT + TEXT_PADDING;
        int textY = y + (ROW_HEIGHT - minecraft.font.lineHeight) / 2;

        if (itemIcon != null) {
            int iconX = x + ICON_PADDING;
            int iconY = y + (ROW_HEIGHT - ICON_SIZE) / 2;
            guiGraphics.renderItem(itemIcon, iconX, iconY);
        } else {
            textX = x + TEXT_PADDING;
        }

        guiGraphics.drawString(minecraft.font, text, textX, textY, textColor, true);
    }

    public void setGraceSeconds(int graceSeconds) {
        this.graceSeconds = graceSeconds;
    }

    private float interpolateCubic(float x, float x0, float dx) {
        return (float) (1-Math.pow(1-x,3))*dx + x0;
    }

    private int getTransparentWhite(float x) {
        // 100% opacity for 0-0.75
        // linear descent between 0.75 and 1
        float alphaF;

        if (x < 0.75f) {
            alphaF = 1.0f;
        } else {
            alphaF = 1.0f - ((x - 0.75f) / 0.25f);
        }

        alphaF = Math.clamp(alphaF, 0.1f, 1.0f);

        int alpha = (int)(alphaF * 255.0f);
        return (alpha << 24) | 0xFFFFFF;
    }

    private int getColor() {
        // Above 6h remaining -> Green
        // Below 30min -> Red
        // In between -> Green -> Yellow -> Orange -> Red
        if (seconds > STCConfigServer.CONFIG.SAFE_TIME.getAsInt()) return Color.decode("#39a32a").getRGB();
        if (seconds < STCConfigServer.CONFIG.DANGER_TIME.getAsInt()) return Color.decode("#c90808").getRGB();
        float t = ((float)seconds - STCConfigServer.CONFIG.DANGER_TIME.getAsInt()) / (STCConfigServer.CONFIG.SAFE_TIME.getAsInt()-STCConfigServer.CONFIG.DANGER_TIME.getAsInt());

        return interpolateColor(t);
    }

    private int interpolateColor(float t) {
        int rG = 0x39, gG = 0xA3, bG = 0x2A; // green  #39A32A
        int rY = 0xEA, gY = 0xFF, bY = 0x29; // yellow #EAFF29
        int rR = 0xC9, gR = 0x08, bR = 0x08; // red    #C90808

        if (t >= 0.5) {
            double u = (t - 0.5) * 2.0; // [0,1]
            return new Color(
                    (int) (rY + u * (rG - rY)),
                    (int) (gY + u * (gG - gY)),
                    (int) (bY + u * (bG - bY))
            ).getRGB();
        } else {
            double u = t * 2.0; // [0,1]
            return new Color(
                    (int) (rR + u * (rY - rR)),
                    (int) (gR + u * (gY - gR)),
                    (int) (bR + u * (bY - bR))
            ).getRGB();
        }
    }


}
