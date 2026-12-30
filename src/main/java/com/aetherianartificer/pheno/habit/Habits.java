package com.aetherianartificer.pheno.habit;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * When someone last kept up a habit, such as cleaning. A round is due once a day and lasts until enough goes are
 * done. Kept in memory only, so after a restart everyone is due once. Townstead brings its own, by personality.
 */
public final class Habits {
    private static final long DAY = 24000L;
    private static final int GOES = 32;

    private record Round(long began, int goes) {}

    private static final Map<UUID, Map<String, Round>> ROUNDS = new ConcurrentHashMap<>();

    private Habits() {}

    public static boolean due(LivingEntity entity, String habit) {
        Round round = current(entity, habit);
        return round == null || round.goes() < GOES;
    }

    /** Counts one go, or with {@code whole} finishes the round. */
    public static void did(LivingEntity entity, String habit, boolean whole) {
        Round round = current(entity, habit);
        long began = round == null ? entity.level().getGameTime() : round.began();
        int goes = whole ? GOES : round == null ? 1 : round.goes() + 1;
        ROUNDS.computeIfAbsent(entity.getUUID(), id -> new ConcurrentHashMap<>()).put(habit, new Round(began, goes));
    }

    public static void clearAll() {
        ROUNDS.clear();
    }

    static boolean validName(String habit) {
        return habit.matches("[a-z0-9_.-]+");
    }

    /** The round still running today, or null when a new one is due. */
    private static Round current(LivingEntity entity, String habit) {
        Round round = ROUNDS.getOrDefault(entity.getUUID(), Map.of()).get(habit);
        if (round == null) return null;
        long age = entity.level().getGameTime() - round.began();
        return age < 0 || age >= DAY ? null : round;
    }
}
