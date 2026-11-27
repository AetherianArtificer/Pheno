package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.pet.Pets;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Sets where the keeper's pets rest while the keeper sleeps or is away: the nearest building of a
 * {@code building} type (a type or a list), else the keeper's {@code home}, else the building they
 * stand in ({@code here}, the default). {@code inside} picks a spot in it, else just outside. Needs a
 * host that keeps rest spots, and fails without one.
 * <pre>
 * { "type": "pheno:pet_rest", "building": "inn", "inside": false, "entity_type": "minecraft:wolf" }
 * { "type": "pheno:pet_rest", "place": "home", "inside": true }
 * </pre>
 */
public final class PetRestActionType implements ActionType {
    public static final String KEY = "pheno:pet_rest";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        List<String> types = strings(json.get("building"));
        boolean home = "home".equals(GsonHelper.getAsString(json, "place", "here"));
        boolean inside = GsonHelper.getAsBoolean(json, "inside", false);
        ResourceLocation petType = json.has("entity_type") ? DataPackLang.parseId(GsonHelper.getAsString(json, "entity_type")) : null;
        Pets.RestSpot spot = new Pets.RestSpot(List.copyOf(types), home, inside, petType);
        return ctx -> {
            for (LivingEntity keeper : new LivingEntity[]{ctx.entity(), ctx.other()}) {
                if (keeper != null && Pets.rest(keeper, spot)) return;
            }
            ctx.fail();
        };
    }

    private static List<String> strings(@Nullable JsonElement raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isJsonNull()) return out;
        if (raw.isJsonArray()) raw.getAsJsonArray().forEach(e -> out.add(e.getAsString()));
        else out.add(raw.getAsString());
        out.removeIf(String::isBlank);
        return out;
    }
}
