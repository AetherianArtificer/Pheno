package com.aetherianartificer.pheno.habit;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/** True when the entity is due for a habit: {@code { "type": "pheno:habit_due", "habit": "cleaning" }}. */
public final class HabitDueConditionType implements ConditionType {
    public static final String KEY = "pheno:habit_due";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        String habit = GsonHelper.getAsString(json, "habit", "");
        if (!Habits.validName(habit)) return null;
        return ctx -> ctx.entity() != null && Habits.due(ctx.entity(), habit);
    }
}
