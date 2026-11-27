package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Range gene: scales a named body part by a value rolled within {@code [min,max]}
 * (e.g. ear size, tusk length). Display-complete; the actual scaling/rendering
 * is a deferred phase (needs per-villager values + custom render layers).
 *
 * <p>JSON: {@code { "type":"pheno:scaled_part", "part":"ears",
 * "min":0.6, "max":1.0, "model":"pheno:part/elf_ears" }}</p>
 */
public final class ScaledPartPowerType implements PowerType {

    public static final String KEY = "pheno:scaled_part";

    public record Instance(String part, float min, float max, @Nullable ResourceLocation model)
            implements PowerComponent {
        @Override
        public String typeKey() { return KEY; }

    }

    @Override
    public String key() { return KEY; }

    @Override
    public PowerComponent parse(JsonObject json) {
        String part = GsonHelper.getAsString(json, "part", "");
        if (part.isBlank()) return null;
        float min = GsonHelper.getAsFloat(json, "min", 0f);
        float max = GsonHelper.getAsFloat(json, "max", 1f);
        ResourceLocation model = json.has("model")
                ? DataPackLang.parseId(GsonHelper.getAsString(json, "model", ""))
                : null;
        return new Instance(part, min, max, model);
        // TODO(effects): roll a per-villager value in [min,max] and scale `part`;
        // render `model` as a custom layer. Deferred to the gene-effects phase.
    }
}
