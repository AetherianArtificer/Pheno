package com.aetherianartificer.pheno.power;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * What part of the carrier a power describes, so a state can take one part away. A werewolf in
 * beast form suppresses {@code body}: the beast's body replaces the Root's, while how long they
 * live and what they eat stay theirs. Each power type sets a default; a power can set {@code "layer"}.
 */
public enum PowerLayer {
    /** Looks, size, movement, senses and abilities. */
    BODY,
    /** Lifespan, aging, fertility, reproduction, and what the carrier keeps or knows. */
    BEING,
    /** Diet, drink, sleep, temperament and allegiance. */
    HABITS;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable PowerLayer parse(@Nullable String raw) {
        if (raw == null) return null;
        for (PowerLayer layer : values()) {
            if (layer.id().equals(raw.trim().toLowerCase(Locale.ROOT))) return layer;
        }
        return null;
    }
}
