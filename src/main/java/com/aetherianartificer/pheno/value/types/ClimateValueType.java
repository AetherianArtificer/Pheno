package com.aetherianartificer.pheno.value.types;

import com.aetherianartificer.pheno.climate.Climates;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.ValueType;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;

import java.util.Locale;
import java.util.function.ToDoubleFunction;

/**
 * One part of the climate at the focus. {@code field} is one of {@code mean} (the day's mean in
 * Celsius), {@code seasonal} (today's seasonal offset), {@code diurnal} (the day/night offset now),
 * {@code phase} (0 to 1 from the start of spring), {@code swing}, {@code humidity},
 * {@code diurnal_range} (the zone's values) or {@code depth} (blocks of terrain overhead).
 *
 * <p>Without a host climate model, the mean is the biome's own temperature, the offsets and zone
 * values are 0, and without a season mod the phase is 0.</p>
 *
 * <p>JSON: {@code { "type":"pheno:climate", "field":"humidity" }}</p>
 */
public final class ClimateValueType implements ValueType {
    public static final String KEY = "pheno:climate";

    private record Focus(ServerLevel level, BlockPos pos) {}

    @Override public String key() { return KEY; }

    @Override public Value parse(JsonObject json) {
        String field = GsonHelper.getAsString(json, "field", "mean").toLowerCase(Locale.ROOT);
        ToDoubleFunction<Focus> read = switch (field) {
            case "mean" -> f -> Climates.dailyMean(f.level(), f.pos());
            case "seasonal" -> f -> Climates.seasonal(f.level(), f.pos());
            case "diurnal" -> f -> Climates.diurnal(f.level(), f.pos());
            case "phase" -> f -> Climates.yearPhase(f.level()).orElse(0.0);
            case "swing" -> f -> zone(f, Climates.Zone::seasonalSwing);
            case "humidity" -> f -> zone(f, Climates.Zone::humidity);
            case "diurnal_range" -> f -> zone(f, Climates.Zone::diurnalRange);
            case "depth" -> f -> Climates.depth(f.level(), f.pos());
            default -> f -> 0;
        };
        return ctx -> ctx.level() instanceof ServerLevel level ? read.applyAsDouble(new Focus(level, ctx.focusBlock())) : 0;
    }

    private static double zone(Focus focus, java.util.function.ToDoubleFunction<Climates.Zone> part) {
        Climates.Zone zone = Climates.zone(focus.level(), focus.pos());
        return zone == null ? 0 : part.applyAsDouble(zone);
    }
}
