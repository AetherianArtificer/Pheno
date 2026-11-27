package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.data.DataDocuments;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.data.ModGate;
import com.aetherianartificer.pheno.lang.PhenoDiagnostics;
import com.aetherianartificer.pheno.lang.compile.Diagnostic;
import com.aetherianartificer.pheno.lang.compile.Diagnostics;
import com.aetherianartificer.pheno.lang.compile.Severity;
import com.aetherianartificer.pheno.lang.normalize.PhenoNormalizer;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reload listeners for {@code data/<ns>/power/} and {@code data/<ns>/power_grant/}. Register powers first. */
public final class DataPowerLoaders {

    private static final Logger LOGGER = LoggerFactory.getLogger(Pheno.MOD_ID + "/DataPowers");
    private static final Gson GSON = new Gson();
    public static final String GRANT_SCHEMA = "pheno:power_grant/v1";

    private DataPowerLoaders() {}

    /** {@code data/<ns>/power/<path>.json}: one power each, id = file id. */
    public static final class Powers extends SimpleJsonResourceReloadListener {
        public Powers() {
            super(GSON, "power");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager manager, ProfilerFiller profiler) {
            entries = DataDocuments.resolve("power", entries, manager);
            Map<String, String> lang = DataPackLang.loadLangIndex(manager);
            Diagnostics diagnostics = new Diagnostics();
            Map<ResourceLocation, DataPower> parsed = new LinkedHashMap<>();
            for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
                ResourceLocation id = entry.getKey();
                try {
                    JsonObject obj = GsonHelper.convertToJsonObject(entry.getValue(), id.toString());
                    parsed.putAll(DataPowerParser.byId(DataPowerParser.parse(id, obj, lang, diagnostics)));
                } catch (Exception e) {
                    LOGGER.warn("Skipping power {}: {}", id, e.getMessage());
                }
            }
            DataPowers.replacePowers(parsed);
            report("power", diagnostics);
            LOGGER.info("Loaded {} data powers", parsed.size());
        }
    }

    /**
     * {@code data/<ns>/power_grant/<path>.json}:
     * {@code {"powers": ["ns:id", {inline power}], "entities": ["minecraft:player", "#minecraft:undead"],
     * "condition": {...}}}. Entities must be named; an inline power's id is {@code <grant id>/<index>}.
     */
    public static final class Grants extends SimpleJsonResourceReloadListener {
        public Grants() {
            super(GSON, "power_grant");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager manager, ProfilerFiller profiler) {
            entries = DataDocuments.resolve("power_grant", entries, manager);
            Map<String, String> lang = DataPackLang.loadLangIndex(manager);
            Diagnostics diagnostics = new Diagnostics();
            List<DataPowers.Grant> grants = new ArrayList<>();
            Map<ResourceLocation, DataPower> inline = new LinkedHashMap<>();
            for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
                ResourceLocation id = entry.getKey();
                try {
                    JsonObject obj = GsonHelper.convertToJsonObject(entry.getValue(), id.toString());
                    if (obj.has("mods") && ModGate.evaluate(obj.get("mods")) == null) throw new IllegalArgumentException("malformed 'mods' gate");
                    if (!ModGate.allows(obj)) continue;
                    if (obj.has("schema") && !GRANT_SCHEMA.equals(GsonHelper.getAsString(obj, "schema", ""))) {
                        throw new IllegalArgumentException("expected schema '" + GRANT_SCHEMA + "'");
                    }
                    grants.add(parseGrant(id, obj, lang, diagnostics, inline));
                } catch (Exception e) {
                    LOGGER.warn("Skipping power grant {}: {}", id, e.getMessage());
                }
            }
            DataPowers.replaceGrants(grants, inline);
            report("power_grant", diagnostics);
            LOGGER.info("Loaded {} power grants ({} inline powers)", grants.size(), inline.size());
        }
    }

    static DataPowers.Grant parseGrant(ResourceLocation id, JsonObject obj, Map<String, String> lang,
                                               Diagnostics diagnostics, Map<ResourceLocation, DataPower> inline) {
        Set<ResourceLocation> types = new LinkedHashSet<>();
        List<TagKey<EntityType<?>>> tags = new ArrayList<>();
        for (String raw : strings(obj.get("entities"))) {
            boolean tag = raw.startsWith("#");
            ResourceLocation entity = DataPackLang.parseId(tag ? raw.substring(1) : raw);
            if (entity == null) throw new IllegalArgumentException("bad entity '" + raw + "'");
            if (tag) tags.add(DataPowers.entityTag(entity)); else types.add(entity);
        }
        if (types.isEmpty() && tags.isEmpty()) throw new IllegalArgumentException("'entities' must name at least one entity type or tag");

        List<ResourceLocation> powers = new ArrayList<>();
        JsonElement listed = obj.get("powers");
        JsonArray array = listed == null ? new JsonArray() : listed.isJsonArray() ? listed.getAsJsonArray() : single(listed);
        int index = 0;
        for (JsonElement element : array) {
            ResourceLocation ref = DataPowerParser.reference(element);
            if (ref != null) {
                powers.add(ref);
            } else if (element.isJsonObject()) {
                ResourceLocation inlineId = DataPackLang.parseId(id.getNamespace() + ":" + id.getPath() + "/" + index);
                inline.putAll(DataPowerParser.byId(DataPowerParser.parse(inlineId, element.getAsJsonObject(), lang, diagnostics)));
                powers.add(inlineId);
            } else {
                throw new IllegalArgumentException("each power is an id or an inline power object");
            }
            index++;
        }
        if (powers.isEmpty()) throw new IllegalArgumentException("'powers' is empty");

        Condition condition = null;
        if (obj.has("condition")) {
            condition = Conditions.parse(PhenoNormalizer.normalizeCondition(obj.getAsJsonObject("condition")));
            if (condition == null) throw new IllegalArgumentException("invalid condition");
        }
        return new DataPowers.Grant(id, List.copyOf(powers), Set.copyOf(types), List.copyOf(tags), condition);
    }

    private static JsonArray single(JsonElement element) {
        JsonArray array = new JsonArray();
        array.add(element);
        return array;
    }

    private static List<String> strings(JsonElement element) {
        List<String> out = new ArrayList<>();
        if (element == null) return out;
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) if (e.isJsonPrimitive()) out.add(e.getAsString().trim());
        } else if (element.isJsonPrimitive()) {
            out.add(element.getAsString().trim());
        }
        return out;
    }

    private static void report(String source, Diagnostics diagnostics) {
        PhenoDiagnostics.replace(source, diagnostics.all());
        for (Diagnostic d : diagnostics.all()) {
            if (d.severity() == Severity.ERROR) LOGGER.warn("pheno: {}", d.render());
        }
    }
}
