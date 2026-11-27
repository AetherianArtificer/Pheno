package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.climate.Climates;
import com.aetherianartificer.pheno.compat.season.Seasons;
import com.aetherianartificer.pheno.compat.temperature.TemperatureMods;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The climate where the entity stands. Every field is optional and all present fields must match.
 *
 * <p>JSON: {@code { "type":"pheno:climate", "zone":["arid","semi_arid"], "season_kind":"four_seasons",
 * "wet_dry":"dry", "year_phase":{"min":0.3,"max":0.5}, "snowing":false, "snow_cover":true,
 * "underground":false, "air_temperature":{"min":25} }}.</p>
 *
 * <p>{@code zone}, {@code season_kind} and {@code wet_dry} need a host climate model and never match
 * without one; zone ids without a namespace use {@code townstead}. {@code wet_dry} matches only in a
 * wet/dry zone while that phase is on. A {@code year_phase} with min above max wraps across the new
 * year, and never matches without a season mod. {@code air_temperature} needs a temperature mod.</p>
 */
public final class ClimateConditionType implements ConditionType {
    public static final String KEY = "pheno:climate";
    private static final String WET_DRY = "wet_dry";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        List<ResourceLocation> zones = new ArrayList<>();
        if (json.has("zone")) {
            for (String raw : strings(json.get("zone"))) {
                ResourceLocation id = ResourceLocation.tryParse(raw.contains(":") ? raw : "townstead:" + raw);
                if (id != null) zones.add(id);
            }
        }
        String kind = json.has("season_kind") ? GsonHelper.getAsString(json, "season_kind").toLowerCase(Locale.ROOT) : null;
        Boolean wantWet = null;
        if (json.has("wet_dry")) {
            String raw = GsonHelper.getAsString(json, "wet_dry").toLowerCase(Locale.ROOT);
            // A misspelt phase is a condition that never fires, which the author can see.
            if (!raw.equals("wet") && !raw.equals("dry")) return ctx -> false;
            wantWet = raw.equals("wet");
        }
        Boolean wetDry = wantWet;
        double[] phase = range(json, "year_phase");
        double[] air = range(json, "air_temperature");
        Boolean snowing = json.has("snowing") ? GsonHelper.getAsBoolean(json, "snowing") : null;
        Boolean snowCover = json.has("snow_cover") ? GsonHelper.getAsBoolean(json, "snow_cover") : null;
        Boolean underground = json.has("underground") ? GsonHelper.getAsBoolean(json, "underground") : null;
        return ctx -> {
            if (!(ctx.level() instanceof ServerLevel level)) return false;
            BlockPos pos = ctx.pos();
            if (pos == null) return false;
            if (!zones.isEmpty() || kind != null || wetDry != null) {
                Climates.Zone zone = Climates.zone(level, pos);
                if (!zones.isEmpty() && (zone == null || !zones.contains(zone.id()))) return false;
                if (kind != null && (zone == null || !kind.equals(zone.seasonKind()))) return false;
                if (wetDry != null) {
                    if (zone == null || !WET_DRY.equals(zone.seasonKind())) return false;
                    var now = Seasons.wet(level, pos);
                    if (now.isEmpty() || now.get() != wetDry) return false;
                }
            }
            if (phase != null) {
                var now = Climates.yearPhase(level);
                if (now.isEmpty() || !inPhase(now.getAsDouble(), phase[0], phase[1])) return false;
            }
            if (snowing != null || snowCover != null) {
                Climates.Snow snow = Climates.snow(level, pos);
                if (snowing != null && snow.falling() != snowing) return false;
                if (snowCover != null && snow.lying() != snowCover) return false;
            }
            if (underground != null && Climates.underground(level, pos) != underground) return false;
            if (air != null) {
                float celsius = TemperatureMods.worldCelsius(level, pos);
                if (!Float.isFinite(celsius) || celsius < air[0] || celsius > air[1]) return false;
            }
            return true;
        };
    }

    /** True inside [min, max]; a min above max wraps across the year boundary. */
    static boolean inPhase(double phase, double min, double max) {
        return min <= max ? phase >= min && phase <= max : phase >= min || phase <= max;
    }

    private static double[] range(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonObject()) return null;
        JsonObject range = json.getAsJsonObject(key);
        return new double[]{GsonHelper.getAsDouble(range, "min", Double.NEGATIVE_INFINITY),
                GsonHelper.getAsDouble(range, "max", Double.POSITIVE_INFINITY)};
    }

    private static List<String> strings(JsonElement raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isJsonNull()) return out;
        if (raw.isJsonArray()) raw.getAsJsonArray().forEach(e -> out.add(e.getAsString()));
        else out.add(raw.getAsString());
        out.removeIf(String::isBlank);
        return out;
    }
}
