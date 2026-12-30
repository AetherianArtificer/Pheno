package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.need.Needs;
import com.aetherianartificer.pheno.selector.SelectorContext;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.Values;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.Locale;

/**
 * Changes one of the actor's needs. Fails if it can't be changed.
 *
 * <p>JSON: {@code { "type":"pheno:change_need", "need":"my_pack:hunger", "amount":20 }}</p>
 */
public final class ChangeNeedActionType implements ActionType {
    public static final String KEY = "pheno:change_need";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        ResourceLocation id = DataPackLang.parseId(GsonHelper.getAsString(json, "need", ""));
        Value amount = Values.parse(json.get("amount"));
        if (id == null || amount == null) return null;
        String operation = GsonHelper.getAsString(json, "operation", "add").toLowerCase(Locale.ROOT);
        return switch (operation) {
            case "add", "subtract" -> ctx -> {
                double delta = amount.get(SelectorContext.of(ctx));
                if (!Needs.change(ctx.entity(), id, operation.equals("add") ? delta : -delta)) ctx.fail();
            };
            case "set" -> ctx -> {
                if (!Needs.set(ctx.entity(), id, amount.get(SelectorContext.of(ctx)))) ctx.fail();
            };
            default -> null;
        };
    }
}
