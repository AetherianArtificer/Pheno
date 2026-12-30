package com.aetherianartificer.pheno.client.hud;

import com.aetherianartificer.pheno.client.PhenoClientConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The meter settings, or their defaults while the config isn't loaded. */
final class ResourceHudConfig {
    private ResourceHudConfig() {}

    static PhenoClientConfig.Anchor anchor() { return value(PhenoClientConfig.HUD_ANCHOR, PhenoClientConfig.Anchor.PACK_DECIDED); }
    static PhenoClientConfig.Visibility visibility() { return value(PhenoClientConfig.HUD_VISIBILITY, PhenoClientConfig.Visibility.CONTEXTUAL); }
    static PhenoClientConfig.Stack stack() { return value(PhenoClientConfig.HUD_STACK, PhenoClientConfig.Stack.DOWN); }
    static PhenoClientConfig.ExitStyle exitStyle() { return value(PhenoClientConfig.HUD_EXIT_STYLE, PhenoClientConfig.ExitStyle.FADE); }
    static int offsetX() { return value(PhenoClientConfig.HUD_OFFSET_X, 4); }
    static int offsetY() { return value(PhenoClientConfig.HUD_OFFSET_Y, 4); }
    static float scale() { return value(PhenoClientConfig.HUD_SCALE, 1.0).floatValue(); }
    static int holdTicks() { return value(PhenoClientConfig.HUD_HOLD_TICKS, 60); }
    static int fadeTicks() { return value(PhenoClientConfig.HUD_FADE_TICKS, 10); }
    static boolean showValues() { return value(PhenoClientConfig.HUD_SHOW_VALUES, true); }

    private static <T> T value(ModConfigSpec.ConfigValue<T> value, T fallback) {
        return PhenoClientConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
