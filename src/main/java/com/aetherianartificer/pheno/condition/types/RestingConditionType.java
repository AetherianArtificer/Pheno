package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code pheno:resting}: the entity is asleep, optionally in one of the named rest spots
 * ({@code spot}, an id or a list). Rest spots come from a host; without one, a {@code spot} never matches.
 *
 * <p>JSON: {@code { "type":"pheno:resting", "spot":"examplepack:hammock" }}</p>
 */
public final class RestingConditionType implements ConditionType {
    public static final String KEY = "pheno:resting";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        List<ResourceLocation> spots = new ArrayList<>();
        if (json.has("spot")) {
            JsonElement raw = json.get("spot");
            if (raw.isJsonArray()) {
                for (JsonElement element : raw.getAsJsonArray()) {
                    ResourceLocation id = DataPackLang.parseId(element.getAsString());
                    if (id != null) spots.add(id);
                }
            } else {
                ResourceLocation id = DataPackLang.parseId(raw.getAsString());
                if (id != null) spots.add(id);
            }
        }
        return ctx -> {
            if (ctx.entity() == null || !ctx.entity().isSleeping()) return false;
            if (spots.isEmpty()) return true;
            ResourceLocation spot = restSpots.apply(ctx.entity());
            return spot != null && spots.contains(spot);
        };
    }

    private static volatile java.util.function.Function<net.minecraft.world.entity.LivingEntity, ResourceLocation> restSpots = e -> null;

    /** The rest spot a sleeping entity lies in, by id, from a host that defines rest spots. */
    public static void setRestSpots(java.util.function.Function<net.minecraft.world.entity.LivingEntity, ResourceLocation> source) {
        restSpots = source == null ? e -> null : source;
    }
}
