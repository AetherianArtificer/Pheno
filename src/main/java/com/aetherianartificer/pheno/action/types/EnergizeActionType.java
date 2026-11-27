package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.body.BodyEffects;
import com.aetherianartificer.pheno.selector.SelectorContext;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.Values;
import com.google.gson.JsonObject;

/**
 * Restores {@code amount} of the energy that work spends, in the host's own meter (a villager's
 * fatigue, a player's stamina). Without a host there is no such meter and nothing changes.
 */
public final class EnergizeActionType implements ActionType {
    public static final String KEY = "pheno:energize";

    @Override public String key() { return KEY; }

    @Override
    public Action parse(JsonObject json) {
        Value amount = json.has("amount") ? Values.parse(json.get("amount")) : Values.constant(0);
        if (amount == null) return null;
        return ctx -> {
            int value = Math.max(0, (int) Math.round(amount.get(SelectorContext.of(ctx))));
            if (value > 0 && ctx.entity() != null) BodyEffects.energize(ctx.entity(), value);
        };
    }
}
