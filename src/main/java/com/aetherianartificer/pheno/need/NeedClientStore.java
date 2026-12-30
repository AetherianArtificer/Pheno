package com.aetherianartificer.pheno.need;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class NeedClientStore {
    private static final Map<Integer, List<Needs.Reading>> NEEDS = new ConcurrentHashMap<>();

    private NeedClientStore() {}

    public static void accept(NeedsS2CPayload payload) {
        if (payload.needs().isEmpty()) NEEDS.remove(payload.entityId());
        else NEEDS.put(payload.entityId(), payload.needs());
    }

    static List<Needs.Reading> get(int entityId) {
        return NEEDS.getOrDefault(entityId, List.of());
    }

    public static void clear() {
        NEEDS.clear();
    }
}
