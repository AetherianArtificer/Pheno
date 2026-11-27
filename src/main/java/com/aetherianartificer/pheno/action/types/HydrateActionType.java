package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.compat.thirst.ThirstMods;
import com.aetherianartificer.pheno.selector.SelectorContext;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.Values;
import com.google.gson.JsonObject;

/**
 * Restores the immediate and lasting portions of hydration: a host's own meter for its entities
 * (villagers), or a player's meter in whichever thirst mod owns it.
 */
public final class HydrateActionType implements ActionType {
    public static final String KEY = "pheno:hydrate";

    @Override public String key() { return KEY; }

    @Override
    public Action parse(JsonObject json) {
        Value immediate = json.has("immediate") ? Values.parse(json.get("immediate")) : Values.constant(0);
        Value lasting = json.has("lasting") ? Values.parse(json.get("lasting")) : Values.constant(0);
        if (immediate == null || lasting == null) return null;
        return ctx -> {
            if (ctx.entity() == null) return;
            SelectorContext values = SelectorContext.of(ctx);
            int immediateAmount = Math.max(0, (int) Math.round(immediate.get(values)));
            int lastingAmount = Math.max(0, (int) Math.round(lasting.get(values)));
            if (immediateAmount == 0 && lastingAmount == 0) return;
            ThirstMods.hydrate(ctx.entity(), immediateAmount, lastingAmount);
        };
    }
}
