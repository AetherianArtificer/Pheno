package com.aetherianartificer.pheno.body;

import com.aetherianartificer.pheno.compat.temperature.PlayerWarmth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Changes to a body that a host's own meters hold: warming or cooling it, and restoring the energy
 * that work spends. A host answers first. Without one, a player's warmth goes to their temperature
 * mod and nothing else changes, since vanilla has no body temperature or energy meter.
 */
public final class BodyEffects {

    /** A host's meters. Each method returns whether it took the change. */
    public interface Host {
        /** Moves body temperature by {@code celsius} (negative cools). {@code durationTicks} 0 is an instant change. */
        default boolean warm(LivingEntity entity, float celsius, int durationTicks) { return false; }

        default boolean energize(LivingEntity entity, int amount) { return false; }
    }

    private static volatile @Nullable Host host;

    private BodyEffects() {}

    public static void setHost(@Nullable Host model) {
        host = model;
    }

    public static boolean warm(LivingEntity entity, float celsius, int durationTicks) {
        if (entity == null || entity.level().isClientSide || celsius == 0f || !Float.isFinite(celsius)) return false;
        Host h = host;
        if (h != null && h.warm(entity, celsius, durationTicks)) return true;
        return entity instanceof Player player && PlayerWarmth.adjust(player, celsius, durationTicks);
    }

    public static boolean energize(LivingEntity entity, int amount) {
        if (entity == null || entity.level().isClientSide || amount <= 0) return false;
        Host h = host;
        return h != null && h.energize(entity, amount);
    }
}
