package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.body.BodyEffects;
import com.aetherianartificer.pheno.selector.SelectorContext;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.Values;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * {@code pheno:warm} raises and {@code pheno:cool} lowers body temperature by {@code amount} degrees
 * Celsius. {@code duration} in ticks holds the influence that long; 0 is an instant change that
 * decays. A host's own body heat takes it first; a player's goes to their temperature mod.
 */
public final class AdjustBodyTemperatureActionType implements ActionType {
    public static final String WARM = "pheno:warm";
    public static final String COOL = "pheno:cool";

    private final String key;
    private final float sign;

    public AdjustBodyTemperatureActionType(String key, boolean warm) {
        this.key = key;
        this.sign = warm ? 1f : -1f;
    }

    @Override public String key() { return key; }

    @Override
    public Action parse(JsonObject json) {
        Value amount = json.has("amount") ? Values.parse(json.get("amount")) : Values.constant(0);
        if (amount == null) return null;
        int duration = Math.max(0, GsonHelper.getAsInt(json, "duration", 0));
        return ctx -> {
            float degrees = (float) amount.get(SelectorContext.of(ctx));
            if (!Float.isFinite(degrees) || degrees <= 0f || ctx.entity() == null) return;
            BodyEffects.warm(ctx.entity(), degrees * sign, duration);
        };
    }
}
