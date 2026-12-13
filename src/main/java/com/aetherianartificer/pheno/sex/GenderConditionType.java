package com.aetherianartificer.pheno.sex;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonObject;

import java.util.Set;

/**
 * {@code pheno:gender}: the older name for a body test, kept so packs written for it still load.
 * {@code feminine}, {@code masculine} and {@code neutral} test how the bearer presents; {@code male}
 * and {@code female} match a sex of that id, or else one that presents that way. New packs use
 * {@code pheno:sex}.
 */
public final class GenderConditionType implements ConditionType {

    @Override
    public String key() {
        return "pheno:gender";
    }

    @Override
    public Condition parse(JsonObject json) {
        Set<String> names = SexConditionType.names(json.get("is"));
        if (names.isEmpty()) return null;
        return Condition.subjectAware(ctx -> {
            Sexes.Facts facts = Sexes.of(ctx.entity());
            if (facts == null) return false;
            for (String name : names) {
                if (name.equals(facts.id()) || Sexes.Presents.parse(name) == facts.presents()) return true;
            }
            return false;
        });
    }
}
