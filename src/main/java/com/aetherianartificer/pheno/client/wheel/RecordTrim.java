package com.aetherianartificer.pheno.client.wheel;

import net.minecraft.client.gui.Font;

/** Trimming text to the room it actually has. */
final class RecordTrim {

    private RecordTrim() {}

    static String fit(Font font, String text, int room) {
        if (text == null || text.isEmpty() || room <= 0) return "";
        if (font.width(text) <= room) return text;
        String cut = text;
        while (cut.length() > 1 && font.width(cut) > room) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut;
    }
}
