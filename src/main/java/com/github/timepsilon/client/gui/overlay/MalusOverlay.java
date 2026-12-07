package com.github.timepsilon.client.gui.overlay;

import com.github.timepsilon.bankruptcy.PermanentMalus;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The debt maluses the player carries, listed above the timer: name and level on the left, what it does on the right.
 * Only shown while the player has some.
 */
public final class MalusOverlay {

    private static final int LINE = 10;
    private static final int PADDING = 4;
    private static final int COPPER = 0xFF59B292;
    private static final int COPPER_DARK = 0xFF396E59;

    private static Map<String, Integer> maluses = new HashMap<>();

    private MalusOverlay() {}

    public static void setMaluses(Map<String, Integer> received) {
        maluses = new HashMap<>(received);
    }

    private record Line(Component left, Component right) {}

    /** Drawn by the timer overlay, its bottom right corner at right, bottom */
    static void render(GuiGraphics g, Font font, int right, int bottom) {
        if (maluses.isEmpty()) return;

        List<Line> lines = new ArrayList<>();
        for (PermanentMalus malus : PermanentMalus.values()) { // always in the same order
            int stacks = maluses.getOrDefault(malus.name(), 0);
            if (stacks <= 0) continue;
            MutableComponent left = Component.translatable(malus.shortKey()).withColor(0xFFFFAA00);
            if (malus.maxStacks() > 1) {
                left.append(Component.literal(" " + (stacks >= malus.maxStacks() ? "MAX" : roman(stacks)))
                        .withColor(stacks >= malus.maxStacks() ? 0xFFFF5370 : 0xFFFFFF55));
            }
            String value = malus.display(stacks);
            Component effect = Component.literal(value.isEmpty() ? "" : value + " ")
                    .append(Component.translatable(malus.statKey())).withColor(0xFFFF8A80);
            lines.add(new Line(left, effect));
        }
        if (lines.isEmpty()) return;

        Component title = Component.translatable("bankruptcy.stonkstimecore.hud.title");
        int width = font.width(title);
        for (Line line : lines) width = Math.max(width, font.width(line.left()) + 12 + font.width(line.right()));
        width += PADDING * 2;
        int height = PADDING * 2 + LINE + 3 + lines.size() * LINE;
        int x = right - width;
        int y = bottom - height;

        // Dark panel with a copper edge, in the colours of the Time Gear
        g.fill(x, y, right, bottom, 0xB0101418);
        g.fill(x, y, right, y + 1, COPPER);
        g.fill(x, bottom - 1, right, bottom, COPPER_DARK);
        g.fill(x, y, x + 1, bottom, COPPER);
        g.fill(right - 1, y, right, bottom, COPPER_DARK);

        g.drawString(font, title, x + PADDING, y + PADDING, 0xFFFF5370, true);
        g.fill(x + PADDING, y + PADDING + LINE, right - PADDING, y + PADDING + LINE + 1, 0x6059B292);
        int lineY = y + PADDING + LINE + 3;
        for (Line line : lines) {
            g.drawString(font, line.left(), x + PADDING, lineY, 0xFFFFFFFF, true);
            g.drawString(font, line.right(), right - PADDING - font.width(line.right()), lineY, 0xFFFFFFFF, true);
            lineY += LINE;
        }
    }

    private static String roman(int number) {
        int[] values = {40, 10, 9, 5, 4, 1};
        String[] symbols = {"XL", "X", "IX", "V", "IV", "I"};
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                text.append(symbols[i]);
                number -= values[i];
            }
        }
        return text.toString();
    }
}
