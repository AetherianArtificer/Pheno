package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;

/**
 * A race that does not regenerate health naturally from a full hunger bar (it must
 * heal through food items, potions, regeneration effects, or other sources). Mirrors
 * Apoli's no-natural-regen trait. Enforced by canceling the heal that vanilla's food
 * tick performs (see {@code FoodDataNaturalRegenMixin} + the heal listener); other
 * healing is untouched. A future energy-recovery gene covers the needs-system side.
 *
 * <p>JSON: {@code { "type":"pheno:disable_regen" }}</p>
 */
public final class DisableRegenPowerType implements PowerType {

    public static final String KEY = "pheno:disable_regen";

    public record Instance() implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        return new Instance();
    }
}
