package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.action.Actions;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.condition.Conditions;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/**
 * Runs {@code if_action} when {@code condition} holds on the actor, otherwise the
 * optional {@code else_action} (Apoli's meta {@code if_else}).
 *
 * <p>JSON: {@code { "type":"pheno:if_else",
 * "condition":{ "type":"pheno:submerged_in" },
 * "if_action":{...}, "else_action":{...} }}</p>
 */
public final class IfElseActionType implements ActionType {

    public static final String KEY = "pheno:if_else";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        Condition condition = Conditions.parse(json.get("condition"));
        Action ifAction = Actions.parse(json.get("if_action"));
        if (condition == null || ifAction == null) return null;
        @Nullable Action elseAction = json.has("else_action") ? Actions.parse(json.get("else_action")) : null;
        return ctx -> {
            if (condition.test(ConditionContext.of(ctx))) {
                ifAction.run(ctx);
            } else if (elseAction != null) {
                elseAction.run(ctx);
            }
        };
    }
}
