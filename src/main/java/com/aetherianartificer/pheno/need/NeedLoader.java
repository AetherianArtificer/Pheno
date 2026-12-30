package com.aetherianartificer.pheno.need;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.data.ModGate;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.TreeMap;

public final class NeedLoader extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(Pheno.MOD_ID + "/Needs");

    public NeedLoader() { super(new Gson(), "need"); }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, NeedDefinition> loaded = new TreeMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(entry.getValue(), entry.getKey().toString());
                Boolean enabled = ModGate.evaluateDocument(json);
                if (enabled == null) throw new IllegalArgumentException("'mods' or 'requires' is malformed");
                if (enabled) loaded.put(entry.getKey(), NeedDefinition.parse(entry.getKey(), json));
            } catch (Exception exception) {
                LOGGER.warn("Need {} rejected: {}", entry.getKey(),
                        exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            }
        }
        Needs.replaceDefinitions(loaded);
        LOGGER.info("Loaded {} needs", loaded.size());
    }
}
