package com.aetherianartificer.pheno.data;

import org.jetbrains.annotations.Nullable;
//? if neoforge {
import net.neoforged.fml.ModList;
//?} else if forge {
/*import net.minecraftforge.fml.ModList;
*///?}

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Which mods are installed, cached per id. */
public final class Mods {
    private static final Map<String, Boolean> LOADED_CACHE = new ConcurrentHashMap<>();

    private Mods() {}

    public static boolean isLoaded(String modId) {
        if (modId == null || modId.isBlank()) return false;
        ModList mods = ModList.get();
        // No mod loader, as in unit tests: nothing is installed, and nothing is cached.
        if (mods == null) return false;
        return LOADED_CACHE.computeIfAbsent(modId, mods::isLoaded);
    }

    /** The installed version of a mod, or of {@code minecraft}; null when absent. */
    public static @Nullable String version(String modId) {
        ModList mods = ModList.get();
        if (mods == null) return null;
        return mods.getModContainerById(modId)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse(null);
    }

    /** Whether any one of these mods is present. */
    public static boolean anyLoaded(List<String> modIds) {
        if (modIds == null) return false;
        for (String modId : modIds) {
            if (isLoaded(modId)) return true;
        }
        return false;
    }
}
