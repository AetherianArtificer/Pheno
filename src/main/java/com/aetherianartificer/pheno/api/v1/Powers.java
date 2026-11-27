package com.aetherianartificer.pheno.api.v1;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The powers an entity carries, as far as another mod needs them. */
public interface Powers {

    /**
     * Every component of {@code type} among the entity's active powers: the objects a
     * {@link Registrar#power power parser} made. Empty, never null.
     */
    <T> List<T> components(LivingEntity entity, Class<T> type);

    /** Whether the entity has the power {@code id} active now, from any source. */
    boolean has(LivingEntity entity, ResourceLocation id);

    /** Call after the mod's own state changes what its {@link PowerSource} would give, so powers are gathered again. */
    void invalidate(LivingEntity entity);

    /**
     * Fires the custom event {@code event} for {@code pheno:custom} triggers on the bearer's powers. {@code other},
     * {@code pos} and {@code item} may be null. Server only; ignored on a client.
     */
    void fire(LivingEntity bearer, ResourceLocation event, LivingEntity other, BlockPos pos, ItemStack item, float amount);

    /** {@code base} as the entity's {@code pheno:modify_custom} powers for {@code mechanic} change it. */
    float modify(LivingEntity entity, ResourceLocation mechanic, float base);

    /** As {@link #modify(LivingEntity, ResourceLocation, float)}, for a mechanic acting on an item: item-scoped powers test {@code subject}. */
    float modify(LivingEntity entity, ResourceLocation mechanic, float base, ItemStack subject);

    /**
     * Parses a power definition, as in a power file ({@code "type"} and its fields), into a parsed power to hand to
     * {@link PowerSink#add(ResourceLocation, Object)} later, for a mod that keeps its powers parsed. Null when the
     * definition is invalid. The object is opaque: keep it and pass it back, nothing more.
     */
    Object parse(JsonObject definition);

    /**
     * Takes back what a parsed power had applied to the entity (its attribute modifiers), now that the mod's source no
     * longer gives it. Pheno removes these on its own only while the power is still listed, so a source that drops a
     * power calls this as it does.
     */
    void revoke(LivingEntity entity, ResourceLocation id, Object parsed);

    /** Pheno's creature group for the entity, as its powers make it: {@code UNDEAD}, {@code AQUATIC}, ..., or {@code DEFAULT}. */
    String group(LivingEntity entity);
}
