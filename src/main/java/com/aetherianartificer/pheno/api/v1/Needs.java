package com.aetherianartificer.pheno.api.v1;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

/** Needs from {@code data/<namespace>/need}. Clients can read them for entities in view, but not change them. */
public interface Needs {

    /** {@code band} may be empty. */
    record Need(ResourceLocation id, double value, double min, double max, String band) {

        /** From 0 to 1, where 1 is fully met. */
        public double fraction() {
            return (value - min) / (max - min);
        }

        public String nameKey() {
            return "need." + id.getNamespace() + "." + id.getPath().replace('/', '.');
        }

        public String bandKey() {
            return nameKey() + "." + band;
        }
    }

    @FunctionalInterface
    interface BandListener {
        void changed(LivingEntity entity, ResourceLocation need, String from, String to);
    }

    List<Need> of(LivingEntity entity);

    Optional<Need> get(LivingEntity entity, ResourceLocation id);

    /** False if the entity lacks the need or another mod keeps the number. */
    boolean set(LivingEntity entity, ResourceLocation id, double value);

    boolean change(LivingEntity entity, ResourceLocation id, double delta);

    /** Removes a need from entities while {@code test} matches. */
    void suppress(BiPredicate<LivingEntity, ResourceLocation> test);

    /** Server only. */
    void onBandChange(BandListener listener);
}
