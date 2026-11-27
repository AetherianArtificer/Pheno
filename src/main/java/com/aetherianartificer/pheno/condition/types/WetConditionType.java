package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonObject;

/** True in water/rain and while a Townstead villager is still drying. */
public final class WetConditionType implements ConditionType {
    public static final String KEY = "pheno:wet";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        return ctx -> ctx.entity() != null && (ctx.entity().isInWaterOrRain() || com.aetherianartificer.pheno.PhenoHooks.reading("wetness", ctx.entity()) > .01);
    }
}
