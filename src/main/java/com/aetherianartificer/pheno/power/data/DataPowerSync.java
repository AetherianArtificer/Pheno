package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.PhenoNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps clients told which data powers each entity carries: checked once a second per carrier, sent
 * to the entity (a player) and everyone tracking it when the set changes, and to a watcher when it
 * starts tracking the entity.
 */
public final class DataPowerSync {

    private static final int INTERVAL = 20;
    private static final Map<UUID, List<String>> LAST = new ConcurrentHashMap<>();

    private DataPowerSync() {}

    /** Per-entity server tick; cheap when nothing grants this entity data powers. */
    public static void tick(LivingEntity entity) {
        if (entity.level().isClientSide || (entity.level().getGameTime() + entity.getId()) % INTERVAL != 0) return;
        boolean carries = DataPowers.targets(entity) || CommandGrants.has(entity);
        List<String> previous = LAST.get(entity.getUUID());
        if (!carries && previous == null) return;
        List<String> now = carries ? ids(entity) : List.of();
        if (now.equals(previous)) return;
        if (now.isEmpty()) LAST.remove(entity.getUUID()); else LAST.put(entity.getUUID(), now);
        EntityDataPowersS2CPayload payload = new EntityDataPowersS2CPayload(entity.getId(), now);
        if (entity instanceof ServerPlayer player) PhenoNetwork.sendToPlayer(player, payload);
        PhenoNetwork.sendToTrackingEntity(entity, payload);
    }

    public static void startTracking(ServerPlayer watcher, Entity target) {
        if (!(target instanceof LivingEntity living)) return;
        List<String> ids = LAST.get(living.getUUID());
        if (ids != null && !ids.isEmpty()) PhenoNetwork.sendToPlayer(watcher, new EntityDataPowersS2CPayload(living.getId(), ids));
    }

    /** At login: the catalog, then the player's own powers. */
    public static void login(ServerPlayer player) {
        PhenoNetwork.sendToPlayer(player, DataPowerCatalogS2CPayload.snapshot());
        LAST.remove(player.getUUID());
    }

    /** After a data reload: every player gets the new catalog, and every entity's set is resent on its next check. */
    public static void reloaded(Iterable<ServerPlayer> players) {
        DataPowerCatalogS2CPayload catalog = DataPowerCatalogS2CPayload.snapshot();
        for (ServerPlayer player : players) PhenoNetwork.sendToPlayer(player, catalog);
        LAST.clear();
    }

    public static void forget(UUID entity) {
        LAST.remove(entity);
    }

    public static void clear() {
        LAST.clear();
    }

    private static List<String> ids(LivingEntity entity) {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : DataPowers.activeIds(entity)) out.add(id.toString());
        return out;
    }
}
