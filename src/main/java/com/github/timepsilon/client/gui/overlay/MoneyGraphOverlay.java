package com.github.timepsilon.client.gui.overlay;

import com.github.timepsilon.database.MoneyGraphSeries;
import com.github.timepsilon.packets.server.MoneyGraphPacket;
import com.github.timepsilon.utils.TimeUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Graph of the balance of the connected players over the last hours, shown while the player list key (tab) is held.
 */
public class MoneyGraphOverlay implements LayeredDraw.Layer {
    public static final MoneyGraphOverlay instance = new MoneyGraphOverlay();

    private static final int[] COLORS = {
            0xFFFFD24A, 0xFF5EFFF2, 0xFFFF6B6B, 0xFF7CFF6B, 0xFFC38CFF,
            0xFFFF9F43, 0xFF4AA8FF, 0xFFFF7AD9, 0xFFB8E986, 0xFFFFFFFF
    };
    /** The panel takes this share of the screen width, up to MAX_PANEL_WIDTH */
    private static final float PANEL_SCREEN_SHARE = 0.8f;
    private static final int MAX_PANEL_WIDTH = 640;
    private static final int MAX_plotHeight = 130;
    /** Number of labels on the time axis, "now" included */
    private static final int TIME_LABELS = 5;
    private static final int LEGEND_WIDTH = 110;
    private static final int PADDING = 6;
    private static final int AXIS_LABEL_WIDTH = 44;
    /** A player missing for more buckets than this is drawn with a gap */
    private static final int MAX_BUCKET_GAP = 2;

    private MoneyGraphPacket graph;

    public void setGraph(MoneyGraphPacket graph) {
        this.graph = graph;
    }

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        if (minecraft.options.hideGui || minecraft.screen != null) return;
        if (!minecraft.options.keyPlayerList.isDown()) return;
        if (graph == null || graph.series().isEmpty()) return;

        Font font = minecraft.font;
        List<MoneyGraphSeries> series = withLiveBalance(graph.series().size() > COLORS.length
                ? graph.series().subList(0, COLORS.length)
                : graph.series(), minecraft.player.getGameProfile().getName());

        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (MoneyGraphSeries s : series) {
            for (int money : s.money()) {
                min = Math.min(min, money);
                max = Math.max(max, money);
            }
        }
        if (max == min) max = min + 1;

        int panelWidth = Math.min(MAX_PANEL_WIDTH, (int) (guiGraphics.guiWidth() * PANEL_SCREEN_SHARE));
        int plotWidth = panelWidth - PADDING - AXIS_LABEL_WIDTH - PADDING - LEGEND_WIDTH - PADDING;
        int plotHeight = Math.min(MAX_plotHeight, guiGraphics.guiHeight() / 3);
        int panelHeight = PADDING + font.lineHeight + 4 + plotHeight + 4 + font.lineHeight + PADDING;
        int panelX = (guiGraphics.guiWidth() - panelWidth) / 2;
        int panelY = guiGraphics.guiHeight() - 60 - panelHeight;

        guiGraphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xB0000000);

        int plotX = panelX + PADDING + AXIS_LABEL_WIDTH;
        int plotY = panelY + PADDING + font.lineHeight + 4;
        int windowSeconds = graph.bucketCount() * graph.bucketSeconds();

        guiGraphics.drawString(font, Component.translatable("gui.stonkstimecore.money_graph.title", formatDuration(windowSeconds)), plotX, panelY + PADDING, 0xFFFFFFFF);

        // Axes and horizontal grid
        guiGraphics.fill(plotX, plotY + plotHeight, plotX + plotWidth, plotY + plotHeight + 1, 0xFF808080);
        guiGraphics.fill(plotX - 1, plotY, plotX, plotY + plotHeight + 1, 0xFF808080);
        for (int i = 0; i <= 2; i++) {
            int y = plotY + i * plotHeight / 2;
            if (i < 2) guiGraphics.fill(plotX, y, plotX + plotWidth, y + 1, 0x40FFFFFF);
            String label = TimeUtils.formatMoney(max - i * (max - min) / 2);
            guiGraphics.drawString(font, label, plotX - 4 - font.width(label), y - font.lineHeight / 2, 0xFFAAAAAA);
        }

        // Time axis
        int labelY = plotY + plotHeight + 4;
        int steps = TIME_LABELS - 1;
        for (int i = 0; i <= steps; i++) {
            int x = plotX + i * plotWidth / steps;
            String label = i == steps
                    ? Component.translatable("gui.stonkstimecore.money_graph.now").getString()
                    : "-" + formatDuration(windowSeconds * (steps - i) / steps);
            int labelX = Math.min(x - font.width(label) / 2, plotX + plotWidth - font.width(label));
            guiGraphics.drawString(font, label, labelX, labelY, 0xFFAAAAAA);
            if (i > 0 && i < steps) guiGraphics.fill(x, plotY, x + 1, plotY + plotHeight, 0x20FFFFFF);
        }

        // Lines and legend
        int legendX = plotX + plotWidth + PADDING;
        for (int i = 0; i < series.size(); i++) {
            MoneyGraphSeries s = series.get(i);
            int color = COLORS[i];
            drawSeries(guiGraphics, s, color, plotX, plotY, plotWidth, plotHeight, min, max);

            int rowY = plotY + i * (font.lineHeight + 2);
            if (rowY + font.lineHeight > plotY + plotHeight + 4 + font.lineHeight) continue;
            guiGraphics.fill(legendX, rowY + 2, legendX + 5, rowY + 7, color);
            String name = font.plainSubstrByWidth(s.name(), LEGEND_WIDTH - 50);
            guiGraphics.drawString(font, name, legendX + 8, rowY, 0xFFFFFFFF);
            String last = TimeUtils.formatMoney(s.money().getLast());
            guiGraphics.drawString(font, last, legendX + LEGEND_WIDTH - font.width(last), rowY, color);
        }
    }

    /**
     * Replaces the last point of the local player with the balance of the timer, updated every second,
     * so that the own line moves between two graphs sent by the server.
     */
    private List<MoneyGraphSeries> withLiveBalance(List<MoneyGraphSeries> series, String localName) {
        if (TimerOverlay.instance.isOut()) return series;
        long nowBucket = System.currentTimeMillis() / 1000 / graph.bucketSeconds();
        int offset = (int) Math.min(graph.bucketCount() - 1, Math.max(0, nowBucket - graph.firstBucket()));
        int balance = TimerOverlay.instance.getMoney();

        List<MoneyGraphSeries> result = new ArrayList<>(series.size());
        for (MoneyGraphSeries s : series) {
            if (!s.name().equals(localName) || s.buckets().isEmpty()) {
                result.add(s);
                continue;
            }
            List<Integer> buckets = new ArrayList<>(s.buckets());
            List<Integer> money = new ArrayList<>(s.money());
            if (buckets.getLast() >= offset) {
                money.set(money.size() - 1, balance);
            } else {
                buckets.add(offset);
                money.add(balance);
            }
            result.add(new MoneyGraphSeries(s.name(), buckets, money));
        }
        return result;
    }

    /** @return e.g. "45m", "2h" or "1h30" */
    static String formatDuration(int seconds) {
        int minutes = Math.round(seconds / 60f);
        if (minutes < 60) return minutes + "m";
        int hours = minutes / 60;
        int rest = minutes % 60;
        return rest == 0 ? hours + "h" : hours + "h" + String.format("%02d", rest);
    }

    private void drawSeries(GuiGraphics guiGraphics, MoneyGraphSeries s, int color, int plotX, int plotY, int plotWidth, int plotHeight, int min, int max) {
        int lastBucket = Math.max(1, graph.bucketCount() - 1);
        int previousX = -1;
        int previousY = -1;
        int previousBucket = -1;

        for (int i = 0; i < s.buckets().size(); i++) {
            int bucket = s.buckets().get(i);
            int x = plotX + bucket * (plotWidth - 1) / lastBucket;
            int y = plotY + plotHeight - 1 - (int) ((long) (s.money().get(i) - min) * (plotHeight - 1) / (max - min));

            if (previousBucket >= 0 && bucket - previousBucket <= MAX_BUCKET_GAP) {
                // One column per pixel, joined vertically to the previous column
                int lastY = previousY;
                for (int px = previousX + 1; px <= x; px++) {
                    int py = previousY + (y - previousY) * (px - previousX) / Math.max(1, x - previousX);
                    guiGraphics.fill(px, Math.min(lastY, py), px + 1, Math.max(lastY, py) + 1, color);
                    lastY = py;
                }
            } else {
                guiGraphics.fill(x, y, x + 1, y + 1, color);
            }
            previousX = x;
            previousY = y;
            previousBucket = bucket;
        }
    }
}
