package com.aetherianartificer.pheno.client.input;

import com.aetherianartificer.pheno.Pheno;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a pack has to say about the keybinds the catalogue discovers. */
public final class KeybindDetails {

    private KeybindDetails() {}

    private static final Logger LOGGER = LoggerFactory.getLogger(Pheno.MOD_ID + "/KeybindDetails");
    /** Later folders win. The first two are from before the wheel moved here. */
    private static final List<String> FOLDERS = List.of("townstead", "ancestral_roots", Pheno.MOD_ID);

    public record Detail(String icon, String name, String source) {
        public static final Detail NONE = new Detail("", "", "");
    }

    private static volatile Map<String, Detail> DETAILS = Map.of();

    /** What a pack declared for this binding; every field may be empty. */
    public static Detail of(String keybind) {
        return keybind == null ? Detail.NONE : DETAILS.getOrDefault(keybind, Detail.NONE);
    }

    /** {@code override} when a pack gave one, otherwise what the game reported. */
    public static String pick(String override, String fallback) {
        return override == null || override.isEmpty() ? fallback : override;
    }

    /** Reloads the mapping. */
    public static void reload(ResourceManager manager) {
        Map<String, Detail> merged = new LinkedHashMap<>();
        int files = 0;
        Map<ResourceLocation, Resource> found = new LinkedHashMap<>();
        for (String folder : FOLDERS) {
            found.putAll(manager.listResources(folder + "/keybind", path -> path.getPath().endsWith(".json")));
        }
        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            try (InputStream in = entry.getValue().open();
                 InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) {
                    LOGGER.warn("keybind {} is not an object, skipping", entry.getKey());
                    continue;
                }
                JsonObject json = parsed.getAsJsonObject();
                if (json.has("schema") && FOLDERS.stream().noneMatch(folder -> (folder + ":keybind/v1").equals(GsonHelper.getAsString(json, "schema")))) {
                    LOGGER.warn("keybind {} has an unknown schema, skipping", entry.getKey());
                    continue;
                }
                if (!json.has("bindings") || !json.get("bindings").isJsonObject()) {
                    LOGGER.warn("keybind {} declares no 'bindings' object, skipping", entry.getKey());
                    continue;
                }
                for (Map.Entry<String, JsonElement> pair
                        : json.getAsJsonObject("bindings").entrySet()) {
                    Detail detail = parseDetail(pair.getValue());
                    if (detail != null) merged.put(pair.getKey(), detail);
                }
                files++;
            } catch (Exception ex) {
                // One bad file costs its own bindings, not the whole mapping.
                LOGGER.warn("Failed to read keybind {}: {}", entry.getKey(), ex.getMessage());
            }
        }
        DETAILS = Map.copyOf(merged);
        LOGGER.info("Loaded details for {} keybind(s) from {} file(s)", merged.size(), files);
    }

    private static Detail parseDetail(JsonElement element) {
        if (element.isJsonPrimitive()) {
            return new Detail(element.getAsString(), "", "");
        }
        if (!element.isJsonObject()) return null;
        JsonObject object = element.getAsJsonObject();
        return new Detail(
                GsonHelper.getAsString(object, "icon", ""),
                GsonHelper.getAsString(object, "name", ""),
                GsonHelper.getAsString(object, "source", ""));
    }
}
