package com.aetherianartificer.pheno.client;

import com.aetherianartificer.pheno.Pheno;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** How the resource meters are drawn on this client. */
public final class PhenoClientConfig {
    private PhenoClientConfig() {}

    public enum Anchor {
        TOP_LEFT, TOP_CENTER, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT, PACK_DECIDED
    }
    public enum Visibility { CONTEXTUAL, NOT_AT_REST, ALWAYS, NEVER }
    public enum Stack { DOWN, RIGHT }
    public enum ExitStyle { INSTANT, FADE, SLIDE, FLICKER }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Anchor> HUD_ANCHOR;
    public static final ModConfigSpec.EnumValue<Visibility> HUD_VISIBILITY;
    public static final ModConfigSpec.EnumValue<Stack> HUD_STACK;
    public static final ModConfigSpec.EnumValue<ExitStyle> HUD_EXIT_STYLE;
    public static final ModConfigSpec.IntValue HUD_OFFSET_X;
    public static final ModConfigSpec.IntValue HUD_OFFSET_Y;
    public static final ModConfigSpec.DoubleValue HUD_SCALE;
    public static final ModConfigSpec.IntValue HUD_HOLD_TICKS;
    public static final ModConfigSpec.IntValue HUD_FADE_TICKS;
    public static final ModConfigSpec.BooleanValue HUD_SHOW_VALUES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("resource_hud");
        HUD_ANCHOR = b.comment("Screen anchor for resource meters, or PACK_DECIDED to use each resource's datapack anchor.")
                .defineEnum("anchor", Anchor.PACK_DECIDED);
        HUD_OFFSET_X = b.comment("Horizontal pixel offset from the selected anchor, before HUD scale.")
                .defineInRange("offsetX", 4, -4096, 4096);
        HUD_OFFSET_Y = b.comment("Vertical pixel offset from the selected anchor, before HUD scale.")
                .defineInRange("offsetY", 4, -4096, 4096);
        HUD_SCALE = b.comment("Scale of resource meters, in addition to Minecraft's GUI scale.")
                .defineInRange("scale", 1.0, 0.5, 3.0);
        HUD_STACK = b.comment("Direction used when more than one resource meter is visible.")
                .defineEnum("stack", Stack.DOWN);
        HUD_VISIBILITY = b.comment("CONTEXTUAL hides a meter after activity, NOT_AT_REST keeps it while away from its resting value.")
                .defineEnum("visibility", Visibility.CONTEXTUAL);
        HUD_EXIT_STYLE = b.comment("How a contextual meter leaves the HUD.")
                .defineEnum("exitStyle", ExitStyle.FADE);
        HUD_HOLD_TICKS = b.comment("Ticks a contextual meter stays fully visible after it changes.")
                .defineInRange("holdTicks", 60, 0, 1200);
        HUD_FADE_TICKS = b.comment("Ticks the exit transition takes after the hold time.")
                .defineInRange("fadeTicks", 10, 0, 200);
        HUD_SHOW_VALUES = b.comment("Draw the current and maximum values beside resource meters.")
                .define("showValues", true);
        b.pop();
        SPEC = b.build();
    }

    /** Takes over the meter settings Ancestral Roots kept. It drops them when it next loads, so this runs first. */
    public static void takeOldSettings(Path configs) {
        Path old = configs.resolve("ancestral_roots-client.toml");
        Path own = configs.resolve("pheno-client.toml");
        if (Files.exists(own) || !Files.exists(old)) return;
        try {
            List<String> kept = new ArrayList<>();
            boolean meters = false;
            for (String line : Files.readAllLines(old)) {
                if (line.strip().startsWith("[")) meters = line.strip().equals("[resource_hud]");
                if (meters && !line.strip().startsWith("#")) kept.add(line);
            }
            if (!kept.isEmpty()) Files.write(own, kept);
        } catch (IOException e) {
            Pheno.LOGGER.warn("[pheno] Could not read the old meter settings: {}", e.toString());
        }
    }
}
