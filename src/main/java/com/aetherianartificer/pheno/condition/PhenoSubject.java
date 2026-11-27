package com.aetherianartificer.pheno.condition;

import net.minecraft.resources.ResourceLocation;

import java.util.Set;
import java.util.UUID;

/**
 * Someone a condition can be asked about who is not standing in the world: a
 * villager's younger self, a person a fabricated history is about to invent.
 * Only the facts such a person can actually carry, so a condition that needs
 * live world state (light level, nearby blocks) cannot pretend to answer.
 */
public interface PhenoSubject {

    UUID uuid();

    String displayName();

    /** Namespaced profession id, empty for none. */
    String professionId();

    /** The life stage they present as at the moment being asked about, or null when unknown. */
    default @org.jetbrains.annotations.Nullable com.aetherianartificer.pheno.lifestage.LifeStage lifeStage() {
        return null;
    }

    /** Open semantic tags of the life stage they present as at the moment being asked about. */
    default Set<ResourceLocation> lifeStageTags() {
        return Set.of();
    }

    /**
     * A host mod's richer view of this subject (its life stage, bonds, social knowledge), or null
     * when the subject carries none of that kind. Conditions a host mod registers read it here.
     */
    default <T> T facet(Class<T> type) {
        return null;
    }

    /**
     * A chronicle counter for this subject. Live, this is the server's exact
     * tally; for someone being fabricated it is what their own invented history
     * has accumulated so far, so "the first meal they ever cooked" means the same
     * thing in both places.
     */
    default int counter(String key) {
        return 0;
    }
}
