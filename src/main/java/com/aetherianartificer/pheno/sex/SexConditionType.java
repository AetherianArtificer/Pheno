package com.aetherianartificer.pheno.sex;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * {@code pheno:sex}: the bearer's sex. Every field given must hold: {@code is} (a sex id or a list),
 * {@code presents} (feminine, masculine or neutral, or a list), {@code carries} and {@code fertile}
 * (true or false). An entity no host gives a sex never matches.
 * <pre>
 * { "type": "pheno:sex", "is": ["queen", "drone"] }
 * { "type": "pheno:sex", "presents": "feminine" }
 * { "type": "pheno:sex", "carries": true }
 * </pre>
 */
public final class SexConditionType implements ConditionType {

    @Override
    public String key() {
        return "pheno:sex";
    }

    @Override
    public Condition parse(JsonObject json) {
        Set<String> ids = names(json.get("is"));
        Set<Sexes.Presents> presents = EnumSet.noneOf(Sexes.Presents.class);
        for (String name : names(json.get("presents"))) {
            Sexes.Presents p = Sexes.Presents.parse(name);
            if (p == null) return null;
            presents.add(p);
        }
        Boolean carries = json.has("carries") ? json.get("carries").getAsBoolean() : null;
        Boolean fertile = json.has("fertile") ? json.get("fertile").getAsBoolean() : null;
        if (ids.isEmpty() && presents.isEmpty() && carries == null && fertile == null) return null;
        return Condition.subjectAware(ctx -> test(ctx, ids, presents, carries, fertile));
    }

    private static boolean test(ConditionContext ctx, Set<String> ids, Set<Sexes.Presents> presents,
                                Boolean carries, Boolean fertile) {
        Sexes.Facts facts = Sexes.of(ctx.entity());
        if (facts == null) return false;
        if (!ids.isEmpty() && !ids.contains(facts.id())) return false;
        if (!presents.isEmpty() && !presents.contains(facts.presents())) return false;
        if (carries != null && carries != facts.carries()) return false;
        return fertile == null || fertile == facts.fertile();
    }

    static Set<String> names(JsonElement value) {
        Set<String> out = new HashSet<>();
        if (value == null) return out;
        if (value.isJsonArray()) {
            for (JsonElement e : value.getAsJsonArray()) out.add(e.getAsString().toLowerCase(Locale.ROOT));
        } else {
            out.add(value.getAsString().toLowerCase(Locale.ROOT));
        }
        return out;
    }
}
