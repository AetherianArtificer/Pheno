package com.aetherianartificer.pheno.power;

import com.google.gson.JsonObject;

/**
 * A kind of power data can declare by {@code "type"} (for example {@code pheno:attribute}). It
 * parses the JSON into a {@link PowerComponent} that Pheno's appliers act on. A host mod adapts
 * these into its own grant sources (genes, learned skills, malady stages).
 *
 * <p>Register implementations once at startup via {@link PowerTypes#register}.</p>
 */
public interface PowerType {

    /** Wire key matched against a power JSON's {@code "type"}. */
    String key();

    /** Parse this type's config; return {@code null} if invalid. */
    PowerComponent parse(JsonObject json);

    /**
     * Same as {@link #parse(JsonObject)} but with the data-pack lang index, for types that carry
     * localized labels in their config. Defaults to the lang-free overload.
     */
    default PowerComponent parse(JsonObject json, java.util.Map<String, String> lang) {
        return parse(json);
    }

    /**
     * Whether a source's standard condition gates this power's presence. Behavior types that
     * already evaluate their condition with their own event context keep false.
     */
    default boolean conditionControlsExpression() { return false; }

    /** The part of the carrier powers of this type describe, unless the data sets {@code "layer"}. */
    default PowerLayer layer() {
        return PowerLayer.BODY;
    }

    /**
     * A type-derived slot for a power that declares none, so powers of this type that occupy the
     * same conceptual slot collapse into one (a genetics host treats it as the locus). Null means
     * the power's own id is its slot.
     */
    @org.jetbrains.annotations.Nullable
    default net.minecraft.resources.ResourceLocation defaultLocus(PowerComponent component) {
        return null;
    }
}
