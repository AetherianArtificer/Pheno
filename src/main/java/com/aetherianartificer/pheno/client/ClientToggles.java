package com.aetherianartificer.pheno.client;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Per entity, the power ids whose toggle-mode ability the server last said is ON. */
public final class ClientToggles {
    private static final Map<Integer, Set<String>> TOGGLES = new ConcurrentHashMap<>();

    private ClientToggles() {}

    public static void set(int entityId, List<String> ids) {
        Set<String> set = ConcurrentHashMap.newKeySet();
        set.addAll(ids);
        TOGGLES.put(entityId, set);
    }

    public static boolean isToggled(int entityId, String id) {
        Set<String> set = TOGGLES.get(entityId);
        return set != null && set.contains(id);
    }

    public static void clear() {
        TOGGLES.clear();
    }
}
