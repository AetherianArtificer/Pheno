package com.aetherianartificer.pheno.client.wheel;

import com.aetherianartificer.pheno.client.ui.Palette;
import net.minecraft.client.gui.GuiGraphics;

/** The dial's own drawing kit: discs, annulus scanlines, tiny numerals and the wax boss. */
final class WheelArt {

    private WheelArt() {}

    interface RingPainter {
        int colorAt(int sector, double within, int dx, int dy);
    }

    static int halfAt(int radius, int dy) {
        double unit = (Math.abs(dy) + 0.5) / radius;
        if (unit >= 1) return 0;
        return (int) Math.round(radius * Math.sqrt(1 - unit * unit));
    }

    static void paintRing(GuiGraphics g, int cx, int cy, int outer, int inner, int sectors,
                          RingPainter painter) {
        double step = 2 * Math.PI / sectors;
        for (int dy = -outer; dy <= outer; dy++) {
            int span = halfAt(outer, dy);
            if (span <= 0) continue;
            int solid = halfAt(inner, dy);
            if (solid <= 0) {
                paintRow(g, cx, cy, dy, -span, span, sectors, step, painter);
            } else {
                paintRow(g, cx, cy, dy, -span, -solid - 1, sectors, step, painter);
                paintRow(g, cx, cy, dy, solid + 1, span, sectors, step, painter);
            }
        }
    }

    private static void paintRow(GuiGraphics g, int cx, int cy, int dy, int from, int to,
                                 int sectors, double step, RingPainter painter) {
        if (from > to) return;
        int runStart = from;
        int runColor = 0;
        for (int dx = from; dx <= to; dx++) {
            double angle = Math.atan2(dy, dx) + Math.PI / 2 + step / 2;
            while (angle < 0) angle += 2 * Math.PI;
            while (angle >= 2 * Math.PI) angle -= 2 * Math.PI;
            double position = angle / step;
            int sector = (int) position % sectors;
            int color = painter.colorAt(sector, position - Math.floor(position), dx, dy);
            if (dx == from) {
                runColor = color;
                continue;
            }
            if (color != runColor) {
                if (runColor != 0) g.fill(cx + runStart, cy + dy, cx + dx, cy + dy + 1, runColor);
                runStart = dx;
                runColor = color;
            }
        }
        if (runColor != 0) g.fill(cx + runStart, cy + dy, cx + to + 1, cy + dy + 1, runColor);
    }

    static void rim(GuiGraphics g, int cx, int cy, int outer, int inner) {
        for (int dy = -outer; dy <= outer; dy++) {
            int span = halfAt(outer, dy);
            if (span <= 0) continue;
            float t = (1f - (float) dy / outer) / 2f;
            int color = t > 0.72f ? mix(Palette.BRASS, Palette.BRASS_HOT, (t - 0.72f) / 0.28f)
                    : mix(Palette.BRASS_DEEP, Palette.BRASS, t / 0.72f);
            int solid = halfAt(inner, dy);
            if (solid <= 0 || solid >= span) {
                g.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, color);
            } else {
                g.fill(cx - span, cy + dy, cx - solid, cy + dy + 1, color);
                g.fill(cx + solid + 1, cy + dy, cx + span + 1, cy + dy + 1, color);
            }
        }
    }

    private static int mix(int from, int to, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = (from >> shift) & 0xFF;
            int b = (to >> shift) & 0xFF;
            out |= (a + Math.round((b - a) * k)) << shift;
        }
        return out;
    }

    static void disc(GuiGraphics g, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = halfAt(radius, dy);
            if (half > 0) g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    static void hub(GuiGraphics g, int cx, int cy, int radius, boolean armed) {
        disc(g, cx, cy, radius, 0xFF120D07);
        disc(g, cx, cy, radius - 1, armed ? 0xFF2E2314 : 0xFF191208);
    }

    private static final String[] CANCEL = {
            "110000011", "011000110", "001101100", "000111000", "000010000",
            "000111000", "001101100", "011000110", "110000011"};

    static void cancelMark(GuiGraphics g, int cx, int cy, int color) {
        for (int row = 0; row < CANCEL.length; row++) {
            for (int col = 0; col < CANCEL[row].length(); col++) {
                if (CANCEL[row].charAt(col) == '1') {
                    g.fill(cx - 4 + col, cy - 4 + row, cx - 3 + col, cy - 3 + row, color);
                }
            }
        }
    }

    static void switchMark(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 8, y + 5, 0xFF1A1208);
        g.fill(x + 1, y + 1, x + 7, y + 4, on ? 0xFF4A3A20 : 0xFF241A0E);
        int knob = on ? x + 4 : x + 1;
        g.fill(knob, y + 1, knob + 3, y + 4, on ? Palette.BRASS_HOT : 0xFF6E6350);
    }

    static void sparkMark(GuiGraphics g, int x, int y, int color) {
        g.fill(x + 2, y, x + 3, y + 5, color);
        g.fill(x, y + 2, x + 5, y + 3, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + 3, y + 3, x + 4, y + 4, color);
    }

    static void socket(GuiGraphics g, int cx, int cy, int size) {
        int x = cx - size / 2;
        int y = cy - size / 2;
        g.fill(x, y, x + size, y + size, 0xFF171009);
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF1E1509);
        g.fill(x + 1, y + 1, x + size - 1, y + 2, 0xFF100B06);
        g.fill(x + 1, y + size - 2, x + size - 1, y + size - 1, 0xFF3A2E1E);
    }


    private static final String[][] DIGITS = {
            {"111", "101", "101", "101", "111"}, {"010", "110", "010", "010", "111"},
            {"111", "001", "111", "100", "111"}, {"111", "001", "111", "001", "111"},
            {"101", "101", "111", "001", "001"}, {"111", "100", "111", "001", "111"},
            {"111", "100", "111", "101", "111"}, {"111", "001", "001", "001", "001"},
            {"111", "101", "111", "101", "111"}, {"111", "101", "111", "001", "111"}};

    static void digit(GuiGraphics g, int x, int y, int value, int color) {
        String[] rows = DIGITS[Math.floorMod(value, 10)];
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < 3; col++) {
                if (rows[row].charAt(col) == '1') {
                    g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
                }
            }
        }
    }

    static void number(GuiGraphics g, int right, int y, int value, int color) {
        int digits = value >= 10 ? 2 : 1;
        int x = right - digits * 4 + 1;
        if (digits == 2) digit(g, x, y, value / 10, color);
        digit(g, x + (digits == 2 ? 4 : 0), y, value % 10, color);
    }
}
