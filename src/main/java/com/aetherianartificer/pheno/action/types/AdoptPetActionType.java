package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.pet.Pets;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;

/**
 * Gives the keeper a new pet of {@code entity_type}, beside them. The keeper is the entity, else the
 * other side of the action. An {@code essential} pet is downed instead of killed, where a host has a
 * downed state. Fails when nobody can keep it.
 * <pre>
 * { "type": "pheno:adopt", "entity_type": "minecraft:wolf", "essential": true }
 * </pre>
 */
public final class AdoptPetActionType implements ActionType {
    public static final String KEY = "pheno:adopt";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        ResourceLocation type = DataPackLang.parseId(GsonHelper.getAsString(json, "entity_type", ""));
        if (type == null) return null;
        boolean essential = GsonHelper.getAsBoolean(json, "essential", false);
        return ctx -> {
            var entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(type).orElse(null);
            if (entityType == null || !(ctx.level() instanceof ServerLevel level)) {
                ctx.fail();
                return;
            }
            for (LivingEntity keeper : new LivingEntity[]{ctx.entity(), ctx.other()}) {
                if (keeper != null && Pets.adopt(level, entityType, keeper, essential) != null) return;
            }
            ctx.fail();
        };
    }
}
