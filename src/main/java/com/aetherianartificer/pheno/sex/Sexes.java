package com.aetherianartificer.pheno.sex;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * An entity's sex, as whichever host knows it reports it. A host with its own model answers first
 * (Ancestral Roots); readers registered by integrations come next (MCA's genders). Null means no host
 * knows, and every sex test fails closed.
 */
public final class Sexes {

    /** How a body presents: what body shape, features and other mods' gendered fields follow. */
    public enum Presents {
        FEMININE, MASCULINE, NEUTRAL;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static @Nullable Presents parse(String text) {
            if (text == null) return null;
            return switch (text.toLowerCase(Locale.ROOT)) {
                case "feminine", "female" -> FEMININE;
                case "masculine", "male" -> MASCULINE;
                case "neutral", "none", "androgynous" -> NEUTRAL;
                default -> null;
            };
        }
    }

    /**
     * What a sex is, as far as conditions care: its id ({@code female}, {@code drone}...), how it
     * presents, whether it carries offspring, and whether it can breed at all.
     */
    public record Facts(String id, Presents presents, boolean carries, boolean fertile) {}

    private static volatile @Nullable Function<LivingEntity, Facts> host;
    private static final CopyOnWriteArrayList<Function<LivingEntity, Facts>> READERS = new CopyOnWriteArrayList<>();

    private Sexes() {}

    /** The host whose model answers first. Returning null leaves an entity to the readers. */
    public static void setHost(@Nullable Function<LivingEntity, Facts> model) {
        host = model;
    }

    /** Adds a reader that answers after the host (an integration's own genders). */
    public static void registerReader(Function<LivingEntity, Facts> reader) {
        READERS.add(reader);
    }

    public static @Nullable Facts of(LivingEntity entity) {
        if (entity == null) return null;
        Function<LivingEntity, Facts> h = host;
        if (h != null) {
            Facts facts = h.apply(entity);
            if (facts != null) return facts;
        }
        for (Function<LivingEntity, Facts> reader : READERS) {
            Facts facts = reader.apply(entity);
            if (facts != null) return facts;
        }
        return null;
    }
}
