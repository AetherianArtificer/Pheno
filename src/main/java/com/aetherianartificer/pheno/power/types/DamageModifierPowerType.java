package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.damagesource.DamageType;
import org.jetbrains.annotations.Nullable;

/**
 * Scales incoming damage of a given type or type tag by {@code modifier}
 * (0 = immune, &lt;1 = resistant, &gt;1 = vulnerable), optionally gated by a
 * {@link Condition}. Applied by {@code DamageHandler}.
 *
 * <p>JSON: {@code { "type":"pheno:damage_modifier",
 * "damage_tag":"minecraft:is_fire", "modifier":0.0 }}</p>
 */
public final class DamageModifierPowerType implements PowerType {

    public static final String KEY = "pheno:damage_modifier";

    public record Instance(@Nullable TagKey<DamageType> damageTag,
                           @Nullable ResourceLocation damageType,
                           float modifier,
                           @Nullable Condition condition,
                           @Nullable com.aetherianartificer.pheno.condition.damage.DamageCondition damageCondition)
            implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        TagKey<DamageType> damageTag = null;
        if (json.has("damage_tag")) {
            ResourceLocation tagId = DataPackLang.parseId(GsonHelper.getAsString(json, "damage_tag", ""));
            if (tagId != null) damageTag = TagKey.create(Registries.DAMAGE_TYPE, tagId);
        }
        ResourceLocation damageType = json.has("damage_type")
                ? DataPackLang.parseId(GsonHelper.getAsString(json, "damage_type", ""))
                : null;
        com.aetherianartificer.pheno.condition.damage.DamageCondition damageCondition =
                json.has("damage_condition")
                        ? com.aetherianartificer.pheno.condition.damage.DamageConditions.parse(
                                json.get("damage_condition"))
                        : null;
        if (damageTag == null && damageType == null && damageCondition == null) return null;
        float modifier = GsonHelper.getAsFloat(json, "modifier", 1f);
        Condition condition = json.has("condition") ? Conditions.parse(json.get("condition")) : null;
        return new Instance(damageTag, damageType, modifier, condition, damageCondition);
    }
}
