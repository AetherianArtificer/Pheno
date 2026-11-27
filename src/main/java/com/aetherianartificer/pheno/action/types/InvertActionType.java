package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionContext;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.action.Actions;
import com.google.gson.JsonObject;

/**
 * Runs the wrapped bi-entity action with the actor and target swapped (Apoli's
 * bi-entity {@code invert}). No-op when there is no counterpart.
 *
 * <p>JSON: {@code { "type":"pheno:invert",
 * "action":{ "type":"pheno:mount" } }}</p>
 */
public final class InvertActionType implements ActionType {

    public static final String KEY = "pheno:invert";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        Action inner = Actions.parse(json.get("action"));
        if (inner == null) return null;
        return ctx -> {
            if (ctx.other() != null) inner.run(ctx.retarget(ctx.other(), ctx.entity()));
        };
    }
}
