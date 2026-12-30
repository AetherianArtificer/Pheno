package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.need.Needs;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.HashSet;
import java.util.Set;

/**
 * Checks a need's amount and band.
 *
 * <p>JSON: {@code { "type":"pheno:need", "need":"my_pack:hunger", "band":["starving", "hungry"] }}</p>
 */
public final class NeedConditionType implements ConditionType {
    public static final String KEY = "pheno:need";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        ResourceLocation id = DataPackLang.parseId(GsonHelper.getAsString(json, "need", ""));
        if (id == null) return null;
        double min = GsonHelper.getAsDouble(json, "min", -Double.MAX_VALUE);
        double max = GsonHelper.getAsDouble(json, "max", Double.MAX_VALUE);
        Set<String> bands = new HashSet<>();
        if (json.has("band")) {
            JsonElement raw = json.get("band");
            if (raw.isJsonArray()) raw.getAsJsonArray().forEach(band -> bands.add(band.getAsString()));
            else bands.add(raw.getAsString());
        }
        return ctx -> {
            Needs.Reading need = Needs.get(ctx.entity(), id);
            return need != null && need.value() >= min && need.value() <= max
                    && (bands.isEmpty() || bands.contains(need.band()));
        };
    }
}
