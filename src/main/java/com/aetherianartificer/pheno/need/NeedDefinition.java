package com.aetherianartificer.pheno.need;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.Actions;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.data.PhenoSchema;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.Values;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hunger, hygiene and the like. Higher is better. With {@code value}, another mod keeps the number.
 * {@code answers} is the Pheno reading it stands in for, such as {@code hunger}.
 */
public record NeedDefinition(
        ResourceLocation id,
        List<Carrier> entities,
        @Nullable Condition condition,
        double min,
        double max,
        double start,
        @Nullable Change drain,
        @Nullable Change refill,
        @Nullable Value value,
        @Nullable String answers,
        boolean synced,
        List<Band> bands) {

    public static final String SCHEMA = "pheno:need/v1";

    /** An entity type or tag. */
    public record Carrier(ResourceLocation id, boolean tag) {}

    public record Change(double perSecond, @Nullable Condition when, @Nullable Condition unless) {}

    /** {@code whileIn} runs every second. */
    public record Band(String id, double below, @Nullable Action onEnter, @Nullable Action whileIn) {}

    public NeedDefinition {
        entities = List.copyOf(entities);
        bands = List.copyOf(bands);
    }

    public boolean stored() {
        return value == null;
    }

    public double clamp(double amount) {
        return Math.max(min, Math.min(max, amount));
    }

    public @Nullable Band band(double amount) {
        for (Band band : bands) if (amount < band.below()) return band;
        return null;
    }

    public static NeedDefinition parse(ResourceLocation id, JsonObject json) {
        PhenoSchema.validateRequired(json, SCHEMA);
        double min = 0;
        double max = 100;
        if (json.has("range")) {
            JsonArray range = GsonHelper.getAsJsonArray(json, "range");
            if (range.size() != 2) throw new IllegalArgumentException("'range' must be [min, max]");
            min = range.get(0).getAsDouble();
            max = range.get(1).getAsDouble();
        }
        if (!Double.isFinite(min) || !Double.isFinite(max) || min >= max) {
            throw new IllegalArgumentException("'range' requires finite min < max");
        }
        Value value = null;
        if (json.has("value")) {
            for (String key : new String[]{"start", "drain", "refill"}) {
                if (json.has(key)) throw new IllegalArgumentException("'" + key + "' cannot be combined with 'value'");
            }
            value = Values.parse(json.get("value"));
            if (value == null) throw new IllegalArgumentException("'value' is not a valid Pheno value");
        }
        double start = GsonHelper.getAsDouble(json, "start", max);
        if (!Double.isFinite(start) || start < min || start > max) {
            throw new IllegalArgumentException("'start' must be inside the range");
        }
        String answers = GsonHelper.getAsString(json, "answers", "").trim();
        return new NeedDefinition(id, carriers(json), condition(json, "condition"), min, max, start,
                change(json, "drain"), change(json, "refill"), value, answers.isEmpty() ? null : answers,
                GsonHelper.getAsBoolean(json, "synced", true), bands(json, min, max));
    }

    private static List<Carrier> carriers(JsonObject json) {
        if (!json.has("entities")) throw new IllegalArgumentException("'entities' is required");
        JsonElement raw = json.get("entities");
        List<Carrier> out = new ArrayList<>();
        for (JsonElement element : raw.isJsonArray() ? raw.getAsJsonArray() : List.of(raw)) {
            String name = element.getAsString();
            boolean tag = name.startsWith("#");
            ResourceLocation id = DataPackLang.parseId(tag ? name.substring(1) : name);
            if (id == null) throw new IllegalArgumentException("'" + name + "' is not an entity type or tag");
            out.add(new Carrier(id, tag));
        }
        if (out.isEmpty()) throw new IllegalArgumentException("'entities' is empty");
        return out;
    }

    private static @Nullable Condition condition(JsonObject json, String key) {
        if (!json.has(key)) return null;
        Condition condition = Conditions.parse(json.get(key));
        if (condition == null) throw new IllegalArgumentException("'" + key + "' is not a valid Pheno condition");
        return condition;
    }

    private static @Nullable Action action(JsonObject json, String key) {
        if (!json.has(key)) return null;
        Action action = Actions.parse(json.get(key));
        if (action == null) throw new IllegalArgumentException("'" + key + "' is not a valid Pheno action");
        return action;
    }

    private static @Nullable Change change(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonObject change = GsonHelper.getAsJsonObject(json, key);
        double seconds = GsonHelper.getAsDouble(change, "every_seconds", 1);
        double amount = GsonHelper.getAsDouble(change, "amount", 1);
        if (!Double.isFinite(seconds) || seconds <= 0 || !Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("'" + key + "' requires every_seconds above 0 and an amount of 0 or more");
        }
        return new Change(amount / seconds, condition(change, "when"), condition(change, "unless"));
    }

    private static List<Band> bands(JsonObject json, double min, double max) {
        if (!json.has("bands")) return List.of();
        List<Band> out = new ArrayList<>();
        Set<String> names = new HashSet<>();
        JsonArray array = GsonHelper.getAsJsonArray(json, "bands");
        double previous = min;
        for (int i = 0; i < array.size(); i++) {
            JsonObject band = GsonHelper.convertToJsonObject(array.get(i), "band");
            String name = GsonHelper.getAsString(band, "id", "").trim();
            if (name.isEmpty() || !names.add(name)) {
                throw new IllegalArgumentException("band ids must be non-empty and unique");
            }
            boolean last = i == array.size() - 1;
            if (last == band.has("below")) {
                throw new IllegalArgumentException("every band but the last needs 'below', and the last has none");
            }
            double below = last ? Double.POSITIVE_INFINITY : GsonHelper.getAsDouble(band, "below");
            if (!last && (below <= previous || below > max)) {
                throw new IllegalArgumentException("band '" + name + "' must end above the one before it, inside the range");
            }
            previous = below;
            out.add(new Band(name, below, action(band, "on_enter"), action(band, "while")));
        }
        return out;
    }
}
