package com.aetherianartificer.pheno.power;

import com.aetherianartificer.pheno.Pheno;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Registry of {@link PowerType}s keyed by their wire string. Populated once at startup. */
public final class PowerTypes {
    private static final Map<String, PowerType> TYPES = new LinkedHashMap<>();

    private PowerTypes() {}

    public static void register(PowerType type) {
        if (type == null || type.key() == null) return;
        String key = type.key().toLowerCase(Locale.ROOT);
        PowerType existing = TYPES.put(key, type);
        if (existing != null) {
            Pheno.LOGGER.warn("Power type '{}' overwritten (was {}, now {})", key,
                    existing.getClass().getName(), type.getClass().getName());
        }
    }

    public static Optional<PowerType> get(String key) {
        if (key == null) return Optional.empty();
        return Optional.ofNullable(TYPES.get(key.toLowerCase(Locale.ROOT)));
    }

    /** Parses a power JSON by its {@code "type"}; null when the type is unknown or rejects the fields. */
    public static PowerComponent parse(com.google.gson.JsonObject json) {
        if (json == null || !json.has("type") || !json.get("type").isJsonPrimitive()) return null;
        try {
            return get(json.get("type").getAsString()).map(t -> t.parse(json)).orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static Map<String, PowerType> all() {
        return Collections.unmodifiableMap(TYPES);
    }
}
