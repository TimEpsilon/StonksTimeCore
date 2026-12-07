package com.github.timepsilon.client.gui.ad;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Steampunk pixel frame around the ads, in the verdigris copper and glowing cyan of the Time Gear:
 * a riveted copper border, turning gears in the corners, a pressure gauge and puffs of steam.
 */
final class AdFrame {

    // Time Gear palette
    private static final int OUTLINE = 0xFF1C2E28;
    private static final int DARK = 0xFF396E59;
    private static final int SHADE = 0xFF3E816B;
    private static final int COPPER = 0xFF59B292;
    private static final int LIGHT = 0xFF6EC59F;
    private static final int GLOW = 0xFF23E1E6;
    private static final int GLOW_LIGHT = 0xFF75F8FD;
    private static final int GLOW_DARK = 0xFF008087;

    private AdFrame() {}

    /** Around the card spanning x, y, w, h */
    static void render(GuiGraphics g, int x, int y, int w, int h, float time) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // over the items of the ad

        border(g, x, y, w, h, time);
        steam(g, x - 7, y + h / 2, -1, time);
        steam(g, x + w + 7, y + h / 2, 1, time + 37);

        // Big gears in the corners, a small one meshing with each, turning the other way
        float spin = time * 0.04f;
        gear(g, x - 6, y - 6, 11, 10, spin);
        gear(g, x + w + 6, y - 6, 11, 10, -spin);
        gear(g, x - 6, y + h + 6, 11, 10, -spin);
        gear(g, x + w + 6, y + h + 6, 11, 10, spin);
        gear(g, x + 14, y - 10, 6, 7, -spin * 11 / 6f + 0.3f);
        gear(g, x + w - 14, y + h + 10, 6, 7, -spin * 11 / 6f);

        gauge(g, x + w / 2, y - 4, time);
        g.pose().popPose();
    }

    private static void ring(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, float time) {
        // Copper bands from the outside in, lit from the top left
        ring(g, x - 7, y - 7, x + w + 7, y + h + 7, OUTLINE);
        ring(g, x - 6, y - 6, x + w + 6, y + h + 6, SHADE);
        ring(g, x - 5, y - 5, x + w + 5, y + h + 5, COPPER);
        ring(g, x - 4, y - 4, x + w + 4, y + h + 4, COPPER);
        ring(g, x - 3, y - 3, x + w + 3, y + h + 3, SHADE);
        ring(g, x - 2, y - 2, x + w + 2, y + h + 2, OUTLINE);
        g.fill(x - 5, y - 5, x + w + 5, y - 4, LIGHT);
        g.fill(x - 5, y - 5, x - 4, y + h + 5, LIGHT);
        g.fill(x - 5, y + h + 4, x + w + 5, y + h + 5, DARK);
        g.fill(x + w + 4, y - 5, x + w + 5, y + h + 5, DARK);

        // Glowing cyan seam inside the frame, breathing
        int alpha = (int) (150 + 100 * Mth.sin(time * 0.1f));
        ring(g, x - 1, y - 1, x + w + 1, y + h + 1, (alpha << 24) | (GLOW & 0xFFFFFF));

        // Rivets along the bands
        for (int rx = x + 24; rx < x + w - 20; rx += 22) {
            rivet(g, rx, y - 5);
            rivet(g, rx, y + h + 3);
        }
        for (int ry = y + 22; ry < y + h - 18; ry += 22) {
            if (Math.abs(ry - (y + h / 2)) < 10) continue; // the steam vents are there
            rivet(g, x - 5, ry);
            rivet(g, x + w + 3, ry);
        }
    }

    private static void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 2, y + 2, LIGHT);
        g.fill(x + 1, y + 1, x + 2, y + 2, DARK);
        g.fill(x, y, x + 1, y + 1, 0xFFB9F5DC);
    }

    private static void disk(GuiGraphics g, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy + radius * 0.8);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    /** A pixel gear: teeth around a copper disk, a darker ring with holes that show it turning, a glowing hub */
    private static void gear(GuiGraphics g, int cx, int cy, int radius, int teeth, float angle) {
        for (int i = 0; i < teeth; i++) {
            float a = angle + i * Mth.TWO_PI / teeth;
            int tx = cx + Math.round(Mth.cos(a) * (radius + 1));
            int ty = cy + Math.round(Mth.sin(a) * (radius + 1));
            g.fill(tx - 2, ty - 2, tx + 2, ty + 2, OUTLINE);
            g.fill(tx - 1, ty - 1, tx + 1, ty + 1, SHADE);
        }
        disk(g, cx, cy, radius, OUTLINE);
        disk(g, cx, cy, radius - 1, COPPER);
        // Light from the top left
        disk(g, cx - 1, cy - 1, radius - 3, LIGHT);
        disk(g, cx, cy, radius - 3, COPPER);
        disk(g, cx, cy, radius / 2 + 1, SHADE);
        int holes = radius > 8 ? 4 : 3;
        for (int i = 0; i < holes; i++) {
            float a = angle + Mth.PI / holes + i * Mth.TWO_PI / holes;
            int hx = cx + Math.round(Mth.cos(a) * (radius * 0.62f));
            int hy = cy + Math.round(Mth.sin(a) * (radius * 0.62f));
            g.fill(hx - 1, hy - 1, hx + 1, hy + 1, OUTLINE);
        }
        disk(g, cx, cy, Math.max(1, radius / 4), GLOW_DARK);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, GLOW_LIGHT);
    }

    /** Pressure gauge on top, its needle trembling in the red */
    private static void gauge(GuiGraphics g, int cx, int cy, float time) {
        g.fill(cx - 14, cy - 2, cx + 15, cy + 3, OUTLINE); // pipe through the gauge
        g.fill(cx - 14, cy - 1, cx + 15, cy + 2, SHADE);
        g.fill(cx - 14, cy - 1, cx + 15, cy, LIGHT);
        disk(g, cx, cy, 9, OUTLINE);
        disk(g, cx, cy, 8, COPPER);
        disk(g, cx, cy, 6, 0xFF0E1A17);
        // Graduations, the last ones red
        for (int i = 0; i <= 6; i++) {
            float a = Mth.PI * (0.8f + i * 1.4f / 6);
            int tx = cx + Math.round(Mth.cos(a) * 5);
            int ty = cy + Math.round(Mth.sin(a) * 5);
            g.fill(tx, ty, tx + 1, ty + 1, i >= 5 ? 0xFFFF5252 : GLOW);
        }
        float needle = Mth.PI * (2.05f + 0.08f * Mth.sin(time * 0.7f) + 0.05f * Mth.sin(time * 1.9f));
        for (int r = 0; r <= 4; r++) {
            int nx = cx + Math.round(Mth.cos(needle) * r);
            int ny = cy + Math.round(Mth.sin(needle) * r);
            g.fill(nx, ny, nx + 1, ny + 1, 0xFFFF5252);
        }
        g.fill(cx, cy, cx + 1, cy + 1, GLOW_LIGHT);
    }

    /** A vent on the side of the frame, puffing steam outwards (direction -1 left, 1 right) */
    private static void steam(GuiGraphics g, int vx, int vy, int direction, float time) {
        int pipeX = direction < 0 ? vx - 4 : vx;
        g.fill(pipeX, vy - 3, pipeX + 5, vy + 3, OUTLINE);
        g.fill(pipeX, vy - 2, pipeX + 5, vy + 2, COPPER);
        g.fill(pipeX, vy - 2, pipeX + 5, vy - 1, LIGHT);
        int mouth = direction < 0 ? pipeX - 1 : pipeX + 5;
        g.fill(mouth, vy - 4, mouth + 1, vy + 4, OUTLINE);

        for (int k = 0; k < 4; k++) {
            float phase = (time * 0.025f + k / 4f) % 1f;
            int size = 2 + (int) (phase * 5);
            int px = mouth + direction * (2 + (int) (phase * 16)) - (direction < 0 ? size : 0);
            int py = vy - (int) (phase * 14) - size / 2 + (int) (Mth.sin(time * 0.2f + k) * 1.5f);
            int alpha = (int) ((1 - phase) * 0xA0);
            g.fill(px, py, px + size, py + size, (alpha << 24) | 0xE8F6F2);
        }
    }
}
