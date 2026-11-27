package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Boolean ("have it or not") gene: a cosmetic feature a race either has or
 * doesn't (e.g. horns, a glow, webbed hands). Display-complete; applying/rendering
 * the feature is a deferred phase.
 *
 * <p>JSON: {@code { "type":"pheno:cosmetic_feature", "feature":"fae_glow",
 * "model":"pheno:part/fae_glow" }}</p>
 */
public final class CosmeticFeaturePowerType implements PowerType {

    @Override
    public boolean conditionControlsExpression() { return true; }

    public static final String KEY = "pheno:cosmetic_feature";

    public record Instance(String feature, @Nullable ResourceLocation model) implements PowerComponent {
        @Override
        public String typeKey() { return KEY; }

    }

    @Override
    public String key() { return KEY; }

    @Override
    public PowerComponent parse(JsonObject json) {
        String feature = GsonHelper.getAsString(json, "feature", "");
        if (feature.isBlank()) return null;
        ResourceLocation model = json.has("model")
                ? DataPackLang.parseId(GsonHelper.getAsString(json, "model", ""))
                : null;
        return new Instance(feature, model);
        // TODO(effects): render `model` as a custom layer when present. Deferred.
    }
}
