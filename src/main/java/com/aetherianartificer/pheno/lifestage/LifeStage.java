package com.aetherianartificer.pheno.lifestage;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** The stages a body presents as, youngest first. */
public enum LifeStage {
    BABY,
    TODDLER,
    CHILD,
    TEEN,
    ADULT,
    SENIOR;

    public static @Nullable LifeStage parse(@Nullable String raw) {
        if (raw == null) return null;
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
