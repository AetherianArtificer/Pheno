package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.data.ModGate;
import com.aetherianartificer.pheno.lang.compile.Diagnostics;
import com.aetherianartificer.pheno.lang.normalize.PhenoNormalizer;
import com.aetherianartificer.pheno.lang.validate.PhenoValidator;
import com.aetherianartificer.pheno.power.PowerCompanions;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerLayer;
import com.aetherianartificer.pheno.power.PowerType;
import com.aetherianartificer.pheno.power.PowerTypes;
import com.aetherianartificer.pheno.power.types.ResourcePowerType;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses a power document: the shape of a gene file without its genetics. A {@code type} and that
 * type's fields, plus {@code display_name}, {@code description}, {@code icon}, {@code category},
 * {@code layer}, {@code drawback}, {@code condition}, inline {@code resources} and {@code companions},
 * and a {@code mods} gate. Pheno's v2 language (shorthand, units, aliases) applies.
 */
public final class DataPowerParser {

    public static final String POWER_SCHEMA = "pheno:power/v1";

    private DataPowerParser() {}

    /** Parsed power plus its companions, in order (the power first). Empty when the mods gate skips it. */
    public static List<DataPower> parse(ResourceLocation id, JsonObject raw, Map<String, String> lang, Diagnostics diagnostics) {
        if (raw.has("mods") && ModGate.evaluate(raw.get("mods")) == null) {
            throw new IllegalArgumentException("malformed 'mods' gate");
        }
        if (!ModGate.allows(raw)) return List.of();
        JsonObject obj = raw.deepCopy();
        if (obj.has("schema")) {
            String schema = GsonHelper.getAsString(obj, "schema", "");
            if (!POWER_SCHEMA.equals(schema)) throw new IllegalArgumentException("expected schema '" + POWER_SCHEMA + "', got '" + schema + "'");
            obj.remove("schema");
        }
        // Power documents always use the current language version.
        obj.addProperty("pheno_version", 2);
        obj = PhenoNormalizer.normalize(obj);
        PhenoValidator.validateGene(id, obj, diagnostics);
        Map<ResourceLocation, JsonObject> companionConfigs = PowerCompanions.extract(id, obj);

        PowerType type = type(obj);
        PowerComponent component = type.parse(obj, lang);
        if (component == null) throw new IllegalArgumentException("invalid config for type '" + type.key() + "'");
        Component name = obj.has("display_name")
                ? DataPackLang.parseComponent(obj.get("display_name"), id.toString(), lang)
                : Component.literal(id.getPath().substring(id.getPath().lastIndexOf('/') + 1));
        Component description = obj.has("description")
                ? DataPackLang.parseComponent(obj.get("description"), id + ".description", lang) : null;
        ResourceLocation icon = obj.has("icon") ? DataPackLang.parseId(GsonHelper.getAsString(obj, "icon", "")) : null;
        PowerLayer layer = layer(obj, type.layer());

        List<DataPower> out = new ArrayList<>();
        List<ResourceLocation> companionIds = new ArrayList<>(companionConfigs.keySet());
        out.add(new DataPower(id, component, obj, name, description, icon,
                GsonHelper.getAsString(obj, "category", "general"), layer,
                GsonHelper.getAsBoolean(obj, "drawback", false), expression(obj, type), null, List.copyOf(companionIds)));
        for (Map.Entry<ResourceLocation, JsonObject> e : companionConfigs.entrySet()) {
            JsonObject config = e.getValue();
            PowerType companionType = type(config);
            PowerComponent companion = companionType.parse(config, lang);
            if (companion == null) throw new IllegalArgumentException("companion '" + e.getKey() + "' has invalid config");
            String shortName = e.getKey().getPath().substring(e.getKey().getPath().lastIndexOf('/') + 1);
            // A companion on the wheel is named, described and drawn like any power. With no name it reads as its
            // key, capitalised ("Blink", not "blink").
            Component companionName = config.has("display_name")
                    ? DataPackLang.parseComponent(config.get("display_name"), e.getKey().toString(), lang)
                    : Component.literal(titleCase(shortName));
            Component companionDescription = config.has("description")
                    ? DataPackLang.parseComponent(config.get("description"), e.getKey() + ".description", lang) : null;
            ResourceLocation companionIcon = config.has("icon")
                    ? DataPackLang.parseId(GsonHelper.getAsString(config, "icon", "")) : null;
            out.add(new DataPower(e.getKey(), companion, config, companionName, companionDescription, companionIcon,
                    GsonHelper.getAsString(config, "category",
                            ResourcePowerType.KEY.equals(companionType.key()) ? "resource" : "companion"),
                    layer, false, expression(config, companionType), id, List.of()));
        }
        return out;
    }

    /** "blink" reads "Blink", "fire_bolt" reads "Fire Bolt". */
    static String titleCase(String key) {
        StringBuilder out = new StringBuilder();
        for (String word : key.split("[_\\s]+")) {
            if (word.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    /** All of a document's powers keyed by id, for a registry to merge. */
    public static Map<ResourceLocation, DataPower> byId(List<DataPower> powers) {
        Map<ResourceLocation, DataPower> out = new LinkedHashMap<>();
        for (DataPower p : powers) out.put(p.id(), p);
        return out;
    }

    private static PowerType type(JsonObject obj) {
        String key = GsonHelper.getAsString(obj, "type", "");
        return PowerTypes.get(key).orElseThrow(() -> new IllegalArgumentException("unknown power type '" + key + "'"));
    }

    private static Condition expression(JsonObject obj, PowerType type) {
        if (!type.conditionControlsExpression() || !obj.has("condition")) return Conditions.ALWAYS;
        Condition parsed = Conditions.parse(PhenoNormalizer.normalizeCondition(obj.getAsJsonObject("condition")));
        if (parsed == null) throw new IllegalArgumentException("invalid condition");
        return parsed;
    }

    private static PowerLayer layer(JsonObject obj, PowerLayer fallback) {
        if (!obj.has("layer")) return fallback;
        PowerLayer layer = PowerLayer.parse(GsonHelper.getAsString(obj, "layer", ""));
        if (layer == null) throw new IllegalArgumentException("'layer' must be body, being or habits");
        return layer;
    }

    /** Parses a document that may be a bare id or an inline power object; null id means use {@code inlineId}. */
    @Nullable
    public static ResourceLocation reference(com.google.gson.JsonElement element) {
        return element.isJsonPrimitive() ? DataPackLang.parseId(element.getAsString()) : null;
    }
}
