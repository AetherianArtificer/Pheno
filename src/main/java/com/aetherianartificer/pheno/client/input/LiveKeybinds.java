package com.aetherianartificer.pheno.client.input;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** What the mod that owns a binding says about it right now. */
public final class LiveKeybinds {

    private LiveKeybinds() {}

    /** Answers for the bindings one mod owns, and returns null for everything else. */
    public interface Source {
        /** Details as they stand, or null when this source does not own the binding. */
        KeybindDetails.Detail resolve(String keybind);
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();

    public static void register(Source source) {
        if (source != null && !SOURCES.contains(source)) SOURCES.add(source);
    }

    /** The first source to claim this binding, or {@link KeybindDetails.Detail#NONE}. */
    public static KeybindDetails.Detail resolve(String keybind) {
        if (keybind == null || keybind.isEmpty()) return KeybindDetails.Detail.NONE;
        for (Source source : SOURCES) {
            try {
                KeybindDetails.Detail detail = source.resolve(keybind);
                if (detail != null) return detail;
            } catch (Exception ignored) {
                // A bridge that throws has declined.
            }
        }
        return KeybindDetails.Detail.NONE;
    }
}
