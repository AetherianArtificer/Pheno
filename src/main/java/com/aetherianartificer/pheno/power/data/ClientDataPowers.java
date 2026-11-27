package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerTypes;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The client's copy of the data-power catalog and of which data powers each tracked entity
 * carries. Plain data with no client-only types, so the shared power source can read it.
 */
public final class ClientDataPowers {

    private static volatile Map<ResourceLocation, PowerComponent> catalog = Map.of();
    private static final Map<Integer, List<ResourceLocation>> ENTITIES = new ConcurrentHashMap<>();

    private ClientDataPowers() {}

    static void setCatalog(List<DataPowerCatalogS2CPayload.Entry> entries) {
        Map<ResourceLocation, PowerComponent> next = new ConcurrentHashMap<>();
        for (DataPowerCatalogS2CPayload.Entry entry : entries) {
            ResourceLocation id = ResourceLocation.tryParse(entry.id());
            if (id == null) continue;
            try {
                JsonObject json = JsonParser.parseString(entry.json()).getAsJsonObject();
                PowerComponent component = PowerTypes.parse(json);
                if (component != null) next.put(id, component);
            } catch (RuntimeException ignored) {
                // A power the client cannot parse simply goes unpredicted; the server still applies it.
            }
        }
        catalog = next;
        invalidateAll();
    }

    static void setEntity(int entityId, List<String> ids) {
        if (ids.isEmpty()) {
            ENTITIES.remove(entityId);
        } else {
            List<ResourceLocation> parsed = new ArrayList<>(ids.size());
            for (String id : ids) {
                ResourceLocation rl = ResourceLocation.tryParse(id);
                if (rl != null) parsed.add(rl);
            }
            ENTITIES.put(entityId, List.copyOf(parsed));
        }
        invalidateAll();
    }

    public static boolean has(int entityId) {
        return ENTITIES.containsKey(entityId);
    }

    public static List<ResourceLocation> ids(int entityId) {
        return ENTITIES.getOrDefault(entityId, List.of());
    }

    public static @Nullable PowerComponent component(ResourceLocation id) {
        return catalog.get(id);
    }

    public static void clear() {
        catalog = Map.of();
        ENTITIES.clear();
    }

    /** Client power caches are per entity and short-lived; bumping the source revision refreshes them. */
    private static void invalidateAll() {
        com.aetherianartificer.pheno.power.Powers.dataReloaded();
    }
}
