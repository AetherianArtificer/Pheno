package com.aetherianartificer.pheno.value.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.need.Needs;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.ValueType;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/**
 * A need's amount, or {@code fallback} for an entity without it.
 *
 * <p>JSON: {@code { "type":"pheno:need", "need":"my_pack:hunger", "of":"other", "fallback":100 }}</p>
 */
public final class NeedValueType implements ValueType {
    public static final String KEY = "pheno:need";

    @Override public String key() { return KEY; }

    @Override
    public Value parse(JsonObject json) {
        ResourceLocation id = DataPackLang.parseId(GsonHelper.getAsString(json, "need", ""));
        if (id == null) return null;
        boolean other = "other".equalsIgnoreCase(GsonHelper.getAsString(json, "of", "self"));
        double fallback = GsonHelper.getAsDouble(json, "fallback", 0);
        return context -> {
            Needs.Reading need = Needs.get(other ? context.other() : context.self(), id);
            return need == null ? fallback : need.value();
        };
    }
}
