package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.selector.Selector;
import com.aetherianartificer.pheno.selector.Selectors;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/**
 * Makes an outline glow, optionally only while a {@link Condition} holds.
 *
 * <p>Without {@code on} the holder itself glows. Applied server-side via the forced-glowing
 * flag, which syncs to all viewers; the outline colour follows vanilla team colouring (custom
 * per-gene colour is not yet supported). Maps Apoli's {@code self_glow}.</p>
 *
 * <p>With {@code on} the selected entities glow for the holder alone: the server resolves the
 * selector and sends the holding player the ids, and only that client draws the outline, so
 * nothing is set on the glowing entities. Maps Apoli's {@code entity_glow}.</p>
 *
 * <p>JSON: {@code { "type":"pheno:glow",
 * "condition":{ "type":"pheno:in_fluid", "fluid":"minecraft:water" } }} or
 * {@code { "type":"pheno:glow", "on":{ "radius":8, "where":{ "type":"pheno:hostile" } } }}</p>
 */
public final class GlowPowerType implements PowerType {

    public static final String KEY = "pheno:glow";

    public record Instance(@Nullable Condition condition, @Nullable Selector on) implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        Condition condition = json.has("condition") ? Conditions.parse(json.get("condition")) : null;
        Selector on = null;
        if (json.has("on")) {
            on = Selectors.parse(json.get("on"));
            if (on == null) return null;
        }
        return new Instance(condition, on);
    }
}
