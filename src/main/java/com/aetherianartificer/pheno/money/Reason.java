package com.aetherianartificer.pheno.money;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Why coin was minted, burned or moved. An id is a namespaced name such as {@code ofb:newcomer_purse}.
 * The same id always gives the same instance, so reasons compare by identity and sort by id.
 */
public final class Reason implements Comparable<Reason> {
    private static final Map<String, Reason> KNOWN = new ConcurrentHashMap<>();

    private final String id;

    private Reason(String id) {
        this.id = id;
    }

    public static Reason of(String id) {
        Reason r = id == null ? null : KNOWN.get(id);
        if (r != null) return r;
        if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new IllegalArgumentException("Bad reason id: " + id);
        return KNOWN.computeIfAbsent(id, Reason::new);
    }

    public String id() {
        return id;
    }

    @Override
    public int compareTo(Reason o) {
        return id.compareTo(o.id);
    }

    @Override
    public String toString() {
        return id;
    }
}
