package com.aetherianartificer.pheno.client;

import com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload;
import com.aetherianartificer.pheno.ability.ResourceSyncS2CPayload;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Server syncs a host's UI draws from: the ability loadout (a wheel or hotbar), and the resource
 * bars (a HUD). Pheno keeps the latest of each; listeners hear every update.
 */
public final class PhenoClientEvents {
    private static final List<Consumer<AbilityLoadoutS2CPayload>> LOADOUT = new CopyOnWriteArrayList<>();
    private static final List<Consumer<List<ResourceSyncS2CPayload.Bar>>> RESOURCES = new CopyOnWriteArrayList<>();
    private static volatile AbilityLoadoutS2CPayload loadout;
    private static volatile List<ResourceSyncS2CPayload.Bar> bars = List.of();

    private PhenoClientEvents() {}

    public static void onLoadout(Consumer<AbilityLoadoutS2CPayload> listener) {
        LOADOUT.add(listener);
    }

    public static void onResources(Consumer<List<ResourceSyncS2CPayload.Bar>> listener) {
        RESOURCES.add(listener);
    }

    /** The last loadout the server sent this player, or null before the first. */
    public static AbilityLoadoutS2CPayload loadout() {
        return loadout;
    }

    /** The resource bars the server last sent this player. */
    public static List<ResourceSyncS2CPayload.Bar> bars() {
        return bars;
    }

    public static void acceptLoadout(AbilityLoadoutS2CPayload payload) {
        loadout = payload;
        for (Consumer<AbilityLoadoutS2CPayload> listener : LOADOUT) listener.accept(payload);
    }

    public static void acceptResources(ResourceSyncS2CPayload payload) {
        bars = List.copyOf(payload.bars());
        for (Consumer<List<ResourceSyncS2CPayload.Bar>> listener : RESOURCES) listener.accept(bars);
    }

    public static void clear() {
        loadout = null;
        bars = List.of();
    }
}
