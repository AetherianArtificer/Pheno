package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.aetherianartificer.pheno.reservation.Reservations;
import com.google.gson.JsonObject;

/** True when the current entity is exclusively reserved by any live execution scope. */
public final class ReservedConditionType implements ConditionType {
    public static final String KEY = "pheno:reserved";

    @Override public String key() { return KEY; }

    @Override public Condition parse(JsonObject json) {
        return ctx -> Reservations.isReserved(ctx.entity());
    }
}
