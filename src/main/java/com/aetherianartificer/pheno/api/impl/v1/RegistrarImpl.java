package com.aetherianartificer.pheno.api.impl.v1;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.api.v1.Action;
import com.aetherianartificer.pheno.api.v1.BiEntityCondition;
import com.aetherianartificer.pheno.api.v1.BlockAction;
import com.aetherianartificer.pheno.api.v1.BlockCondition;
import com.aetherianartificer.pheno.api.v1.Condition;
import com.aetherianartificer.pheno.api.v1.ItemAction;
import com.aetherianartificer.pheno.api.v1.ItemCondition;
import com.aetherianartificer.pheno.api.v1.JsonParser;
import com.aetherianartificer.pheno.api.v1.PowerSource;
import com.aetherianartificer.pheno.api.v1.Registrar;
import com.aetherianartificer.pheno.api.v1.Value;
import com.aetherianartificer.pheno.api.v1.result.RegistrationResult;
import com.aetherianartificer.pheno.api.v1.result.RegistrationResult.Status;
import com.aetherianartificer.pheno.power.Power;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * One extension's registrar, open only while its {@code register} runs. Every refusal is logged against the mod and
 * the key; nothing here throws back at the extension.
 */
final class RegistrarImpl implements Registrar {

    /** Mods that may register in the {@code pheno} namespace besides Pheno. */
    private static final Set<String> PHENO_NAMESPACE = Set.of(Pheno.MOD_ID, "townstead");

    private final String modId;
    private boolean open = true;
    private int accepted;

    RegistrarImpl(String modId) {
        this.modId = modId == null ? "?" : modId;
    }

    void close() {
        open = false;
    }

    int accepted() {
        return accepted;
    }

    @Override
    public RegistrationResult action(String key, JsonParser<Action> parser) {
        RegistrationResult admitted = admit("action", key, parser, () -> com.aetherianartificer.pheno.action.ActionTypes.own(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.action.ActionTypes.register(new com.aetherianartificer.pheno.action.ActionType() {
            @Override public String key() { return key; }
            @Override public com.aetherianartificer.pheno.action.Action parse(JsonObject json) {
                Action node = Guard.parse(key, parser, json);
                return node == null ? null : Adapters.action(key, node);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult condition(String key, JsonParser<Condition> parser) {
        RegistrationResult admitted = admit("condition", key, parser, () -> com.aetherianartificer.pheno.condition.ConditionTypes.own(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.condition.ConditionTypes.register(new com.aetherianartificer.pheno.condition.ConditionType() {
            @Override public String key() { return key; }
            @Override public com.aetherianartificer.pheno.condition.Condition parse(JsonObject json) {
                Condition node = Guard.parse(key, parser, json);
                return node == null ? null : Adapters.condition(key, node);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult value(String key, JsonParser<Value> parser) {
        RegistrationResult admitted = admit("value", key, parser, () -> com.aetherianartificer.pheno.value.ValueTypes.own(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.value.ValueTypes.register(new com.aetherianartificer.pheno.value.ValueType() {
            @Override public String key() { return key; }
            @Override public com.aetherianartificer.pheno.value.Value parse(JsonObject json) {
                Value node = Guard.parse(key, parser, json);
                return node == null ? null : Adapters.value(key, node);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult blockAction(String key, JsonParser<BlockAction> parser) {
        RegistrationResult admitted = admit("block action", key, parser, () -> com.aetherianartificer.pheno.action.block.BlockActionTypes.own(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(new com.aetherianartificer.pheno.action.block.BlockActionType() {
            @Override public String key() { return key; }
            @Override public com.aetherianartificer.pheno.action.block.BlockAction parse(JsonObject json) {
                BlockAction node = Guard.parse(key, parser, json);
                return node == null ? null : Adapters.blockAction(key, node);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult blockCondition(String key, JsonParser<BlockCondition> parser) {
        RegistrationResult admitted = admit("block condition", key, parser, () -> com.aetherianartificer.pheno.condition.block.BlockConditions.hasNamespaced(key));
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.condition.block.BlockConditions.registerNamespaced(key, json -> {
            BlockCondition node = Guard.parse(key, parser, json);
            return node == null ? null : Adapters.blockCondition(key, node);
        });
        return admitted;
    }

    @Override
    public RegistrationResult itemAction(String key, JsonParser<ItemAction> parser) {
        RegistrationResult admitted = admit("item action", key, parser, () -> com.aetherianartificer.pheno.action.item.ItemActionTypes.own(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(new com.aetherianartificer.pheno.action.item.ItemActionType() {
            @Override public String key() { return key; }
            @Override public com.aetherianartificer.pheno.action.item.ItemAction parse(JsonObject json) {
                ItemAction node = Guard.parse(key, parser, json);
                return node == null ? null : Adapters.itemAction(key, node);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult itemCondition(String key, JsonParser<ItemCondition> parser) {
        RegistrationResult admitted = admit("item condition", key, parser, () -> com.aetherianartificer.pheno.condition.item.ItemConditions.hasNamespaced(key));
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.condition.item.ItemConditions.registerNamespaced(key, json -> {
            ItemCondition node = Guard.parse(key, parser, json);
            return node == null ? null : Adapters.itemCondition(key, node);
        });
        return admitted;
    }

    @Override
    public RegistrationResult biEntityCondition(String key, JsonParser<BiEntityCondition> parser) {
        RegistrationResult admitted = admit("bi-entity condition", key, parser,
                () -> com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.own(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(new com.aetherianartificer.pheno.condition.bientity.BiEntityConditionType() {
            @Override public String key() { return key; }
            @Override public com.aetherianartificer.pheno.condition.bientity.BiEntityCondition parse(JsonObject json) {
                BiEntityCondition node = Guard.parse(key, parser, json);
                return node == null ? null : Adapters.biEntityCondition(key, node);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult power(String key, JsonParser<Object> parser) {
        RegistrationResult admitted = admit("power", key, parser, () -> com.aetherianartificer.pheno.power.PowerTypes.get(key).isPresent());
        if (!admitted.applied()) return admitted;
        com.aetherianartificer.pheno.power.PowerTypes.register(new com.aetherianartificer.pheno.power.PowerType() {
            @Override public String key() { return key; }
            @Override public PowerComponent parse(JsonObject json) {
                Object made = Guard.parse(key, parser, json);
                return made == null ? null : Adapters.component(key, made);
            }
        });
        return admitted;
    }

    @Override
    public RegistrationResult powerSource(PowerSource source) {
        if (!open) {
            Pheno.LOGGER.warn("Pheno extension {} added a power source after registration closed; ignored", modId);
            return new RegistrationResult(Status.CLOSED, modId, "registration has closed");
        }
        if (source == null) return new RegistrationResult(Status.INVALID_KEY, modId, "no power source given");
        com.aetherianartificer.pheno.power.Powers.register(new SourceAdapter(modId, source));
        accepted++;
        return new RegistrationResult(Status.REGISTERED, modId, "power source");
    }

    /** Whether {@code key} may be registered now: {@code REGISTERED}, or why not (also logged). */
    private RegistrationResult admit(String kind, String key, Object parser, BooleanSupplier taken) {
        if (!open) {
            Pheno.LOGGER.warn("Pheno extension {} registered {} '{}' after registration closed; ignored", modId, kind, key);
            return new RegistrationResult(Status.CLOSED, key, "registration has closed");
        }
        ResourceLocation id = key == null ? null : ResourceLocation.tryParse(key);
        if (parser == null || id == null || key.indexOf(':') < 0 || !key.equals(key.toLowerCase(Locale.ROOT))) {
            Pheno.LOGGER.warn("Pheno extension {} gave a {} an invalid key '{}' (need namespace:path, lower case); ignored",
                    modId, kind, key);
            return new RegistrationResult(Status.INVALID_KEY, key, parser == null ? "no parser given" : "need namespace:path, lower case");
        }
        if (id.getNamespace().equals(Pheno.MOD_ID) && !PHENO_NAMESPACE.contains(modId)) {
            Pheno.LOGGER.warn("Pheno extension {} tried to register {} '{}'; the pheno namespace is Pheno's, so use your own",
                    modId, kind, key);
            return new RegistrationResult(Status.RESERVED_NAMESPACE, key, "the pheno namespace is Pheno's");
        }
        if (taken.getAsBoolean()) {
            Pheno.LOGGER.warn("Pheno extension {} registered {} '{}', which is already taken; the first one stays",
                    modId, kind, key);
            return new RegistrationResult(Status.TAKEN, key, "already registered");
        }
        accepted++;
        return new RegistrationResult(Status.REGISTERED, key, kind);
    }

    /** An extension's power source as Pheno's own: definitions are parsed once per id and reused while unchanged. */
    private static final class SourceAdapter implements com.aetherianartificer.pheno.power.PowerSource {
        private record Parsed(JsonObject json, PowerComponent component) {}

        private final String modId;
        private final PowerSource source;
        private final Map<ResourceLocation, Parsed> parsed = new ConcurrentHashMap<>();

        SourceAdapter(String modId, PowerSource source) {
            this.modId = modId;
            this.source = source;
        }

        @Override
        public boolean supports(LivingEntity entity) {
            try {
                return source.supports(entity);
            } catch (RuntimeException e) {
                Guard.ran(modId + " power source", e);
                return false;
            }
        }

        @Override
        public void collect(LivingEntity entity, List<Power> out) {
            try {
                source.collect(entity, new com.aetherianartificer.pheno.api.v1.PowerSink() {
                    @Override
                    public void add(ResourceLocation id, Object parsed) {
                        if (id == null) return;
                        if (parsed instanceof PowerComponent component) out.add(new Power(id, component));
                        else Guard.once("parsed " + id, "Pheno extension {} gave power {} something Powers.parse did not make; skipped", modId, id);
                    }

                    @Override
                    public void add(ResourceLocation id, JsonObject definition) {
                    if (id == null || definition == null) return;
                    Parsed known = parsed.get(id);
                    if (known == null || !known.json().equals(definition)) {
                        PowerComponent component = com.aetherianartificer.pheno.power.PowerTypes.parse(definition);
                        if (component == null) {
                            Guard.once("source " + id, "Pheno extension {} gave power {} an invalid definition {}; skipped",
                                    modId, id, definition);
                        }
                        known = new Parsed(definition.deepCopy(), component);
                        parsed.put(id, known);
                    }
                    if (known.component() != null) out.add(new Power(id, known.component()));
                    }
                });
            } catch (RuntimeException e) {
                Guard.ran(modId + " power source", e);
            }
        }
    }
}
