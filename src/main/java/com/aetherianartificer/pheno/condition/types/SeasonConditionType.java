package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.compat.season.Season;
import com.aetherianartificer.pheno.compat.season.Seasons;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The season, from whichever season mod is installed. Without one there is no season and nothing
 * matches. {@code wet} and {@code dry} match a wet/dry phase where a host's climate model says the
 * entity stands in one.
 *
 * <p>JSON: {@code { "type":"pheno:season", "season": ["autumn", "winter", "dry"] }}.</p>
 */
public final class SeasonConditionType implements ConditionType {

    public static final String KEY = "pheno:season";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        Set<Season> wanted = EnumSet.noneOf(Season.class);
        boolean wantWet = false, wantDry = false;
        for (String raw : strings(json.get("season"))) {
            String id = raw.trim().toLowerCase(Locale.ROOT);
            if (id.equals("wet")) { wantWet = true; continue; }
            if (id.equals("dry")) { wantDry = true; continue; }
            try {
                wanted.add(Season.valueOf(id.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                // A misspelt season is a condition that never fires, which the author can see.
            }
        }
        boolean wet = wantWet, dry = wantDry;
        return ctx -> {
            if (!(ctx.level() instanceof ServerLevel level)) return false;
            if (!wanted.isEmpty()) {
                var season = Seasons.current(level);
                if (season.isPresent() && wanted.contains(season.get())) return true;
            }
            if ((wet || dry) && ctx.pos() != null) {
                var phase = Seasons.wet(level, ctx.pos());
                return phase.isPresent() && (phase.get() ? wet : dry);
            }
            return false;
        };
    }

    /** A string or a list of strings. */
    private static List<String> strings(JsonElement element) {
        List<String> out = new ArrayList<>();
        if (element == null) return out;
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) if (e.isJsonPrimitive()) out.add(e.getAsString());
        } else if (element.isJsonPrimitive()) {
            out.add(element.getAsString());
        }
        return out;
    }
}
