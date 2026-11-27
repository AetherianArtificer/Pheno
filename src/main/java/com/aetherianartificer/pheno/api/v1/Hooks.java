package com.aetherianartificer.pheno.api.v1;

import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Answers Pheno asks of the mods around it, where it has no source of its own. Each adds to what other mods answer;
 * none replaces it. Safe to call at any time, though setup is the usual place.
 */
public interface Hooks {

    /**
     * A yes/no state the mod tracks for an entity, read by {@code pheno:movement} and the like (for example
     * {@code emoting}, {@code folded}). Several answers for one key combine with or.
     */
    void flag(String key, Predicate<LivingEntity> test);

    /**
     * A number Pheno has no source for (thirst, energy, body temperature). Return NaN for an entity the mod cannot
     * answer for, and the next source is asked.
     */
    void reading(String key, ToDoubleFunction<LivingEntity> reading);

    /** Adds entities that can carry powers. Players always can. */
    void carrier(Predicate<LivingEntity> test);

    /**
     * Whether a body part (an attachment id, for an ability's {@code needs_part}) is lost. Several answers combine with
     * or. Asked on the server and on the bearer's client.
     */
    void partLost(BiPredicate<LivingEntity, String> test);
}
