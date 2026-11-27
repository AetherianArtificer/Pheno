package com.aetherianartificer.pheno.api.impl.v1;

import com.aetherianartificer.pheno.Pheno;
import com.google.gson.JsonObject;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps an extension's failures out of the game: each is logged once per key, and the node does nothing. */
final class Guard {

    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private Guard() {}

    /** Runs an extension's parser; null for a throw (logged) or a rejection. */
    static <T> T parse(String key, com.aetherianartificer.pheno.api.v1.JsonParser<T> parser, JsonObject json) {
        try {
            return parser.parse(json);
        } catch (RuntimeException | LinkageError e) {
            if (REPORTED.add("parse " + key)) Pheno.LOGGER.error("Pheno extension type '{}' failed to parse {}", key, json, e);
            return null;
        }
    }

    /** Logs a node that threw while running, the first time it happens for {@code key}. */
    static void ran(String key, Throwable e) {
        if (REPORTED.add("run " + key)) {
            Pheno.LOGGER.error("Pheno extension type '{}' threw while running; it does nothing when it throws", key, e);
        }
    }

    static void once(String tag, String message, Object... args) {
        if (REPORTED.add(tag)) Pheno.LOGGER.warn(message, args);
    }
}
