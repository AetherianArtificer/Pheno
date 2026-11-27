package com.aetherianartificer.pheno.value.types;

import com.aetherianartificer.pheno.compat.temperature.TemperatureMods;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.ValueType;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;

/**
 * The air temperature in Celsius at the focus, from the installed temperature mod (or a host's
 * climate model). {@code "felt": true} reads what the entity itself feels where a host models it.
 * NaN without a temperature mod, so comparisons on it never pass.
 *
 * <p>JSON: {@code { "type":"pheno:air_temperature", "felt": false }}</p>
 */
public final class AirTemperatureValueType implements ValueType {
    public static final String KEY = "pheno:air_temperature";

    @Override public String key() { return KEY; }

    @Override public Value parse(JsonObject json) {
        boolean felt = GsonHelper.getAsBoolean(json, "felt", false);
        return ctx -> {
            if (!(ctx.level() instanceof ServerLevel level)) return 0;
            if (felt && ctx.self() != null) return TemperatureMods.feltCelsius(ctx.self());
            return TemperatureMods.worldCelsius(level, ctx.focusBlock());
        };
    }
}
