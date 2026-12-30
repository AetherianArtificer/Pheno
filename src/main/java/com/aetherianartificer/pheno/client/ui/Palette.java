package com.aetherianartificer.pheno.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The ink-on-parchment palette the wheel and its screens draw from, plus the colour arithmetic that derives states from it. */
public final class Palette {
    private Palette() {}

    public static final int INK_HEADER = 0xFF1F1305;
    public static final int INK_TEXT = 0xFF3A2410;
    public static final int INK_DIM = 0xFF6E5430;
    public static final int INK_ACCENT = 0xFF8A5A12;

    public static final int INK_GOOD = 0xFF2E5E1E;
    public static final int INK_BAD = 0xFF8C2E1A;

    public static final int CARD = 0xFFF3E7C8;
    public static final int CARD_INK = 0xFF3A2A14;
    public static final int CARD_INK_DIM = 0xFF7A6540;

    public static final int LABEL_LIGHT = 0xFFEBD9AE;
    public static final int LABEL_DIM = 0xFF9C8054;

    public static final int BAR_TRACK = 0xFFB8985C;
    public static final int BAR_FILL = 0xFFFFB347;

    public static final int ROPE = 0xFF5A4426;
    public static final int WARM_GLOW = 0xFFFFE680;


    public static final int DESK = 0xFF3E2C19;
    public static final int DESK_DEEP = 0xFF241A0E;
    public static final int DESK_EDGE = 0xFF1A1208;
    public static final int DESK_LIP = 0xFF5A4128;

    public static final int ALCOVE = 0xFF2A2013;


    public static final int WELL = 0xFF1E150B;
    public static final int WELL_EDGE = 0xFF3B2A17;
    public static final int ROW = 0xFF2A1E10;

    public static final int SLOT = 0xFF150E06;
    public static final int SLOT_EDGE = 0xFF4A3620;

    public static final int LABEL_MID = 0xFFA08A62;

    public static final int LABEL_WARM = 0xFFC4A870;

    public static final int BRASS = 0xFFE8B455;
    public static final int BRASS_DEEP = 0xFF8A5F1E;
    public static final int BRASS_HOT = 0xFFFFF0C8;
    public static final int COLD = 0xFF4A4034;
    public static final int COLD_DEEP = 0xFF3A322A;
    public static final int HOVER_OUTLINE = 0xB0523A18;
    public static final int SELECT_OUTLINE = 0xFF2E1F0C;

    public static final int MENU_GROUND = 0xFF241708;
    public static final int MENU_EDGE = 0xFF6A4E24;
    public static final int MENU_SHADOW = 0x8C000000;
    public static final int MENU_RULE = 0xFF4A3218;
    public static final int MENU_ROW_ON = 0xFF3A2611;
    public static final int MENU_ROW_HOVER = 0xFF2E1F0C;
    public static final int MENU_HEADING = 0xFF8A7048;
    public static final int MENU_TRACK = 0xFF120B04;

    public static final int WAX_SEAL = 0xFFA02020;
    public static final int WAX_RIM = 0xFF701010;

    public static final int TAB_ACTIVE = 0xFFE9D7AD;
    public static final int TAB_IDLE = 0xFF49321B;
    public static final int TAB_HOVER = 0xFF72502B;
    public static final int TAB_BORDER = 0xFF24160B;
    public static final int NAV_INK = 0xFF3E2510;

    public static int dim(int argb, float factor) {
        int a = argb >>> 24;
        int r = Math.round(((argb >> 16) & 0xFF) * factor);
        int g = Math.round(((argb >> 8) & 0xFF) * factor);
        int b = Math.round((argb & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int fade(int argb, float factor) {
        int a = Math.round(((argb >>> 24) == 0 ? 255 : (argb >>> 24)) * factor);
        return (Mth.clamp(a, 0, 255) << 24) | (argb & 0xFFFFFF);
    }

    public static void drawOutline(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    public static void drawBar(GuiGraphics g, int x, int y, int barWidth, float progress, int color) {
        g.fill(x, y, x + barWidth, y + 3, 0x503A2410);
        g.fill(x, y, x + Math.round(barWidth * Mth.clamp(progress, 0f, 1f)), y + 3,
                0xFF000000 | (color & 0xFFFFFF));
    }
}
