package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.aetherianartificer.pheno.condition.PhenoSubject;
import com.aetherianartificer.pheno.lifestage.LifeStage;
import com.aetherianartificer.pheno.lifestage.LifeStages;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * {@code pheno:life_stage}: the stage the subject presents as ({@code stage}: baby, toddler, child,
 * teen, adult or senior, or a list), or an open tag of that stage ({@code tag}). {@code adult}
 * accepts senior too, unless {@code senior_counts_as_adult} is false. Subject-capable.
 * <pre>
 * { "type": "pheno:life_stage", "stage": ["child", "teen"] }
 * { "type": "pheno:life_stage", "tag": "examplepack:can_drink" }
 * </pre>
 */
public final class LifeStageConditionType implements ConditionType {

    public static final String KEY = "pheno:life_stage";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        if (json.has("tag")) {
            if (json.has("stage") || json.has("is")) return null;
            JsonElement value = json.get("tag");
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return null;
            ResourceLocation tag = ResourceLocation.tryParse(value.getAsString());
            if (tag == null) return null;
            return Condition.subjectAware(ctx -> hasTag(ctx, tag));
        }
        Set<LifeStage> stages = EnumSet.noneOf(LifeStage.class);
        JsonElement value = json.has("stage") ? json.get("stage") : json.get("is");
        if (value == null) return null;
        if (value.isJsonArray()) {
            for (JsonElement element : value.getAsJsonArray()) add(stages, element);
        } else {
            add(stages, value);
        }
        if (stages.isEmpty()) return null;
        boolean seniorCountsAsAdult = GsonHelper.getAsBoolean(json, "senior_counts_as_adult", true)
                && stages.contains(LifeStage.ADULT);
        return Condition.subjectAware(ctx -> {
            LifeStage actual = resolve(ctx);
            if (actual == null) return false;
            return stages.contains(actual) || seniorCountsAsAdult && actual == LifeStage.SENIOR;
        });
    }

    private static void add(Set<LifeStage> stages, JsonElement element) {
        if (!(element instanceof JsonPrimitive primitive) || !primitive.isString()) return;
        LifeStage parsed = LifeStage.parse(primitive.getAsString());
        if (parsed != null) stages.add(parsed);
    }

    private static @Nullable LifeStage resolve(ConditionContext ctx) {
        PhenoSubject subject = ctx.subject();
        if (subject != null) return subject.lifeStage();
        LivingEntity entity = ctx.entity();
        return entity == null ? null : LifeStages.of(entity);
    }

    private static boolean hasTag(ConditionContext ctx, ResourceLocation tag) {
        PhenoSubject subject = ctx.subject();
        if (subject != null) return subject.lifeStageTags().contains(tag);
        LivingEntity entity = ctx.entity();
        return entity != null && LifeStages.tags(entity).contains(tag);
    }
}
