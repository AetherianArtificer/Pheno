package com.aetherianartificer.pheno.compat.thirst;

import com.aetherianartificer.pheno.PhenoHooks;
import com.aetherianartificer.pheno.need.Needs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The thirst mod that owns players' thirst. Survival Needs comes first, since it replaces hunger
 * too. The rest go the way Townstead's automatic preference does: Legendary Survival Overhaul,
 * then Thirst Was Reclaimed or Thirst Was Taken (they share a mod id), then Tough As Nails. A
 * backend whose thirst is switched off counts as absent.
 */
public final class ThirstMods {

    /** A host's own hydration meter for entities no thirst mod covers (villagers). */
    public interface HostHydration {
        /** Restores the entity's hydration; returns false when the host does not track this entity. */
        boolean hydrate(LivingEntity entity, int immediate, int lasting);

        /** The entity's thirst, or NaN when the host does not track it. */
        double thirst(LivingEntity entity);
    }

    private static volatile HostHydration host;
    private static volatile ThirstCompatBridge cached;
    private static volatile boolean resolved;

    private ThirstMods() {}

    public static void setHost(@Nullable HostHydration hydration) {
        host = hydration;
    }

    /** The active backend for players, or null when no thirst mod is installed or its thirst is off. */
    public static @Nullable ThirstCompatBridge get() {
        if (!resolved) resolve();
        ThirstCompatBridge bridge = cached;
        return bridge != null && bridge.isThirstEnabled() ? bridge : null;
    }

    private static synchronized void resolve() {
        if (resolved) return;
        ThirstCompatBridge needs = SurvivalNeedsThirstBridge.INSTANCE.isActive() ? SurvivalNeedsThirstBridge.INSTANCE : null;
        ThirstCompatBridge lso = LSOBridge.INSTANCE.isActive() ? LSOBridge.INSTANCE : null;
        ThirstCompatBridge thirst = ThirstWasReclaimedBridge.INSTANCE.isActive()
                ? ThirstWasReclaimedBridge.INSTANCE
                : ThirstWasTakenBridge.INSTANCE.isActive() ? ThirstWasTakenBridge.INSTANCE : null;
        ThirstCompatBridge tan = ToughAsNailsThirstBridge.INSTANCE.isActive() ? ToughAsNailsThirstBridge.INSTANCE : null;
        cached = needs != null ? needs : lso != null ? lso : thirst != null ? thirst : tan;
        resolved = true;
    }

    /** Thirst from the host for its own entities, else the thirst mod's player meter, else NaN. */
    public static double thirst(LivingEntity entity) {
        HostHydration h = host;
        if (h != null) {
            double v = h.thirst(entity);
            if (!Double.isNaN(v)) return v;
        }
        if (entity instanceof Player player) {
            ThirstCompatBridge bridge = get();
            if (bridge != null) return bridge.playerThirst(player);
        }
        return PhenoHooks.reading("thirst", entity);
    }

    /** Restores hydration through the host or the player's thirst mod. No owner means nothing to restore. */
    public static void hydrate(LivingEntity entity, int immediate, int lasting) {
        HostHydration h = host;
        if (h != null && h.hydrate(entity, immediate, lasting)) return;
        if (Needs.restore("thirst", entity, immediate / 20.0)) return;
        if (entity instanceof Player player) {
            ThirstCompatBridge bridge = get();
            if (bridge != null) bridge.restorePlayerThirst(player, immediate, lasting);
        }
    }
}
