package com.aetherianartificer.pheno.mood;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * An entity's mood, as whichever host tracks one reports it: a value (around -15 to 15) and the name
 * of its band ({@code sad}, {@code happy}...). Null means no host tracks this entity's mood.
 */
public final class Moods {

    public record Mood(int value, String band) {}

    private static final CopyOnWriteArrayList<Function<LivingEntity, Mood>> READERS = new CopyOnWriteArrayList<>();

    private Moods() {}

    public static void registerReader(Function<LivingEntity, Mood> reader) {
        READERS.add(reader);
    }

    public static @Nullable Mood of(LivingEntity entity) {
        if (entity == null) return null;
        for (Function<LivingEntity, Mood> reader : READERS) {
            Mood mood = reader.apply(entity);
            if (mood != null) return mood;
        }
        return null;
    }
}
