package com.aetherianartificer.pheno.mood;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * {@code pheno:mood}: the bearer's mood, by value ({@code min}/{@code max}, about -15..15) or by band
 * name ({@code is}: one name or a list, such as {@code sad}, {@code fine} or {@code happy}). An entity
 * no host tracks a mood for never matches.
 */
public final class MoodConditionType implements ConditionType {

    @Override
    public String key() {
        return "pheno:mood";
    }

    @Override
    public Condition parse(JsonObject json) {
        double min = GsonHelper.getAsDouble(json, "min", -Double.MAX_VALUE);
        double max = GsonHelper.getAsDouble(json, "max", Double.MAX_VALUE);
        Set<String> names = new HashSet<>();
        if (json.has("is")) {
            if (json.get("is").isJsonArray()) {
                for (var element : json.getAsJsonArray("is")) names.add(element.getAsString().toLowerCase(Locale.ROOT));
            } else {
                names.add(GsonHelper.getAsString(json, "is", "").toLowerCase(Locale.ROOT));
            }
        }
        return ctx -> test(ctx, min, max, names);
    }

    private static boolean test(ConditionContext ctx, double min, double max, Set<String> names) {
        Moods.Mood mood = Moods.of(ctx.entity());
        if (mood == null) return false;
        if (mood.value() < min || mood.value() > max) return false;
        return names.isEmpty() || names.contains(mood.band().toLowerCase(Locale.ROOT));
    }
}
