package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.condition.Condition;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/**
 * True when the entity keeps a pet that is loaded nearby, optionally of one type, and optionally
 * only one that is downed ({@code "downed": true}) or up ({@code "downed": false}). With {@code "named"}, only one that has (or lacks) a name tag.
 * <pre>
 *   { "type": "pheno:has_pet", "entity_type": "minecraft:wolf", "radius": 32 }
 *   { "type": "pheno:has_pet", "entity_type": "minecraft:wolf", "downed": true }
 * </pre>
 */
public final class HasPetConditionType implements com.aetherianartificer.pheno.condition.ConditionType {
    public static final String KEY = "pheno:has_pet";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        double radius = GsonHelper.getAsDouble(json, "radius", 32);
        ResourceLocation type = json.has("entity_type") ? DataPackLang.parseId(GsonHelper.getAsString(json, "entity_type")) : null;
        Boolean downed = json.has("downed") ? GsonHelper.getAsBoolean(json, "downed") : null;
        Boolean named = json.has("named") ? GsonHelper.getAsBoolean(json, "named") : null;
        return ctx -> ctx.entity() != null && petsOf(ctx.entity(), radius).stream()
                .anyMatch(pet -> (type == null || type.equals(BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType())))
                        && (downed == null || downed == com.aetherianartificer.pheno.PhenoHooks.flag("downed", pet))
                        && (named == null || named == pet.hasCustomName()));
    }

    private static final java.util.List<java.util.function.BiPredicate<net.minecraft.world.entity.Mob, net.minecraft.world.entity.LivingEntity>> KEEPERS =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Adds a way a mob can belong to a keeper beyond vanilla taming (a host's villager pets). */
    public static void registerKeeper(java.util.function.BiPredicate<net.minecraft.world.entity.Mob, net.minecraft.world.entity.LivingEntity> keeps) {
        KEEPERS.add(keeps);
    }

    /** The keeper's living pets within {@code radius}: tamed or owned in vanilla terms, or kept by a host. */
    public static java.util.List<net.minecraft.world.entity.Mob> petsOf(net.minecraft.world.entity.LivingEntity keeper, double radius) {
        java.util.UUID id = keeper.getUUID();
        return keeper.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, keeper.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob != keeper && (mob instanceof net.minecraft.world.entity.OwnableEntity owned
                        && id.equals(owned.getOwnerUUID()) || KEEPERS.stream().anyMatch(k -> k.test(mob, keeper))));
    }
}
