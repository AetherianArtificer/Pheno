package com.aetherianartificer.pheno;

import net.minecraft.resources.ResourceLocation;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Seams a host mod fills in where Pheno would otherwise need to know about it. Each hook has a
 * neutral default, so Pheno works alone.
 */
public final class PhenoHooks {
    private PhenoHooks() {}

    private static volatile Function<String, ResourceLocation> clientTextures = id -> null;

    /** Resolves a texture reference a server synced to the client (for example a data-pack texture). */
    public static void setClientTextureResolver(Function<String, ResourceLocation> resolver) {
        clientTextures = resolver == null ? id -> null : resolver;
    }

    /** The synced texture for a reference, or null to read the reference as a resource id. */
    public static ResourceLocation clientTexture(String ref) {
        return clientTextures.apply(ref);
    }

    /** Answers a config read for a file a host mod owns (scope, file, path), or returns null to read the file. */
    public interface ConfigResolver {
        Object value(String scope, String file, java.util.List<String> path);
    }

    private static final java.util.List<ConfigResolver> CONFIG = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Lets a host mod answer {@code pheno:config} reads of its own files (for example through world overrides). */
    public static void registerConfigResolver(ConfigResolver resolver) {
        CONFIG.add(resolver);
    }

    private static final java.util.List<java.util.function.UnaryOperator<String>> LANG_KEYS =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Registers a rename for pack lang keys: the current name of an old key, or null when it has none. */
    public static void registerLangKeyRename(java.util.function.UnaryOperator<String> rename) {
        LANG_KEYS.add(rename);
    }

    /** The current name of an old pack lang key, or null when no host renamed it. */
    public static String renamedLangKey(String key) {
        for (java.util.function.UnaryOperator<String> rename : LANG_KEYS) {
            String renamed = rename.apply(key);
            if (renamed != null) return renamed;
        }
        return null;
    }

    public static Object configValue(String scope, String file, java.util.List<String> path) {
        for (ConfigResolver resolver : CONFIG) {
            Object value = resolver.value(scope, file, path);
            if (value != null) return value;
        }
        return null;
    }

    private static volatile java.util.function.BiPredicate<LivingEntity, net.minecraft.resources.ResourceLocation> stateOptIn = (e, s) -> false;
    private static volatile java.util.function.Predicate<LivingEntity> villagerBody = e -> false;

    /**
     * Whether a host mod has fitted this entity for a state: a {@code "body": "villager"} state's
     * rig, or a state whose {@code requires} it waives. Defaults to false.
     */
    public static void setStateOptIn(java.util.function.BiPredicate<LivingEntity, net.minecraft.resources.ResourceLocation> test) {
        stateOptIn = test == null ? (e, s) -> false : test;
    }

    public static boolean stateOptedIn(LivingEntity entity, net.minecraft.resources.ResourceLocation state) {
        return stateOptIn.test(entity, state);
    }

    /** Whether the entity already wears a villager-shaped body (for {@code "body": "villager"} states). */
    public static void setVillagerBody(java.util.function.Predicate<LivingEntity> test) {
        villagerBody = test == null ? e -> false : test;
    }

    public static boolean hasVillagerBody(LivingEntity entity) {
        return villagerBody.test(entity);
    }

    private static volatile java.util.function.Predicate<LivingEntity> carriers =
            e -> e instanceof net.minecraft.world.entity.player.Player;
    private static volatile java.util.function.Predicate<LivingEntity> embodiment = e -> true;

    /**
     * Adds entities that can carry powers. Players always can; a host adds its own kinds (villagers,
     * companions). Movement and other hot-path hooks skip everything else.
     */
    public static void addCarrier(java.util.function.Predicate<LivingEntity> test) {
        java.util.function.Predicate<LivingEntity> previous = carriers;
        carriers = previous.or(test);
    }

    public static boolean canCarry(LivingEntity entity) {
        return entity != null && carriers.test(entity);
    }

    /** Whether the entity wears the body its powers describe (a host may let players keep a plain body). */
    public static void setEmbodiment(java.util.function.Predicate<LivingEntity> test) {
        embodiment = test == null ? e -> true : test;
    }

    public static boolean embodied(LivingEntity entity) {
        return embodiment.test(entity);
    }

    /** Decides when a check that runs every {@code interval} ticks is due for an entity. */
    @FunctionalInterface
    public interface Schedule {
        /**
         * {@code phase} is the entity's own tick count for this check; by default it is due when that divides evenly. A
         * host whose entities skip ticks answers true once an interval has passed, so the check is late, never lost.
         */
        boolean due(LivingEntity entity, String check, long phase, int interval);
    }

    private static final Schedule EVERY_INTERVAL = (entity, check, phase, interval) -> phase % interval == 0;
    private static volatile Schedule schedule = EVERY_INTERVAL;

    /** Replaces when interval checks run. Null restores the default. */
    public static void setSchedule(Schedule replacement) {
        schedule = replacement == null ? EVERY_INTERVAL : replacement;
    }

    public static boolean due(LivingEntity entity, String check, long phase, int interval) {
        return schedule.due(entity, check, phase, interval);
    }

    /** How a host empties an equipment slot (a villager's held item may be a display prop or an inventory item). */
    public interface Equipment {
        /** Empties the slot and returns what it held. */
        net.minecraft.world.item.ItemStack take(LivingEntity entity, net.minecraft.world.entity.EquipmentSlot slot);

        /** Empties the slot and removes the item from the entity entirely; returns what it held. */
        default net.minecraft.world.item.ItemStack knockOut(LivingEntity entity, net.minecraft.world.entity.EquipmentSlot slot) {
            return take(entity, slot);
        }
    }

    private static final Equipment VANILLA_EQUIPMENT = (entity, slot) -> {
        net.minecraft.world.item.ItemStack held = entity.getItemBySlot(slot).copy();
        entity.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
        return held;
    };
    private static volatile Equipment equipment = VANILLA_EQUIPMENT;

    public static void setEquipment(Equipment handler) {
        equipment = handler == null ? VANILLA_EQUIPMENT : handler;
    }

    public static Equipment equipment() {
        return equipment;
    }

    /** An entity's body scale on each axis; a host with its own scaling (a villager mod's genetics) replaces it. */
    public interface Scale {
        float horizontal(LivingEntity entity);

        float vertical(LivingEntity entity);
    }

    private static final Scale VANILLA_SCALE = new Scale() {
        @Override
        public float horizontal(LivingEntity entity) {
            //? if >=1.21 {
            return entity.getScale();
            //?} else {
            /*return 1.0f;
            *///?}
        }

        @Override
        public float vertical(LivingEntity entity) {
            return horizontal(entity);
        }
    };
    private static volatile Scale scale = VANILLA_SCALE;

    public static void setScale(Scale source) {
        scale = source == null ? VANILLA_SCALE : source;
    }

    public static Scale scale() {
        return scale;
    }

    private static final java.util.List<java.util.function.Consumer<LivingEntity>> POWER_TICK =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Runs at the start of each throttled power tick for an entity (a host syncing what it expresses). */
    public static void onPowerTick(java.util.function.Consumer<LivingEntity> listener) {
        POWER_TICK.add(listener);
    }

    public static void firePowerTick(LivingEntity entity) {
        for (java.util.function.Consumer<LivingEntity> listener : POWER_TICK) listener.accept(entity);
    }

    /** Changes damage an entity is about to take. */
    @FunctionalInterface
    public interface DamageModifier {
        float modify(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount);
    }

    private static final java.util.List<DamageModifier> DAMAGE = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Adds a damage modifier that runs after the powers' own, before damage triggers hear the amount. */
    public static void addDamageModifier(DamageModifier modifier) {
        DAMAGE.add(modifier);
    }

    public static float modifyDamage(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        for (DamageModifier modifier : DAMAGE) amount = modifier.modify(victim, source, amount);
        return amount;
    }

    private static final java.util.function.BiPredicate<LivingEntity, net.minecraft.world.damagesource.DamageSource> POWERS_GUARD =
            com.aetherianartificer.pheno.prevent.Prevents::tryPreventDeath;
    private static volatile java.util.function.BiPredicate<LivingEntity, net.minecraft.world.damagesource.DamageSource> deathGuard = POWERS_GUARD;

    /**
     * Replaces what keeps an entity alive at the death event. The default is the powers that prevent death
     * ({@code Prevents.tryPreventDeath}); a replacement calls it among its own. Null restores the default.
     */
    public static void setDeathGuard(java.util.function.BiPredicate<LivingEntity, net.minecraft.world.damagesource.DamageSource> guard) {
        deathGuard = guard == null ? POWERS_GUARD : guard;
    }

    public static boolean survivesDeath(LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) {
        return deathGuard.test(entity, source);
    }

    private static volatile java.util.function.Predicate<net.minecraft.world.entity.Mob> wantsLift = mob -> false;

    /** Whether a mob's own AI wants to be airborne now (a host's glide planner), for {@code when_flying} triggers. */
    public static void setWantsLift(java.util.function.Predicate<net.minecraft.world.entity.Mob> test) {
        wantsLift = test == null ? mob -> false : test;
    }

    public static boolean wantsLift(net.minecraft.world.entity.Mob mob) {
        return wantsLift.test(mob);
    }

    private static volatile java.util.function.BiPredicate<LivingEntity, String> partLost = (entity, part) -> false;

    /**
     * Whether any piece of a body part (an attachment id) is lost, for an ability's {@code needs_part}. Pheno has no body
     * parts of its own; without a host, nothing is ever lost. Asked on the server and on the bearer's client.
     */
    public static void setPartLost(java.util.function.BiPredicate<LivingEntity, String> test) {
        partLost = test == null ? (entity, part) -> false : test;
    }

    /** Adds a source of lost parts; several combine with or. */
    public static synchronized void addPartLost(java.util.function.BiPredicate<LivingEntity, String> test) {
        if (test != null) partLost = partLost.or(test);
    }

    public static boolean partLost(LivingEntity entity, String part) {
        return !part.isEmpty() && partLost.test(entity, part);
    }

    /** Where a player's arranged ability loadout (slot to power id) is kept. */
    public interface LoadoutStore {
        java.util.Map<Integer, net.minecraft.resources.ResourceLocation> get(net.minecraft.world.entity.player.Player player);

        void set(net.minecraft.world.entity.player.Player player,
                 java.util.Map<Integer, net.minecraft.resources.ResourceLocation> bySlot, int poolSize);
    }

    private static final LoadoutStore PLAYER_DATA_LOADOUT = new LoadoutStore() {
        private static final String KEY = "pheno_loadout";

        @Override
        public java.util.Map<Integer, net.minecraft.resources.ResourceLocation> get(net.minecraft.world.entity.player.Player player) {
            net.minecraft.nbt.CompoundTag tag = com.aetherianartificer.pheno.marker.PlayerMarkers.root(player).getCompound(KEY);
            java.util.Map<Integer, net.minecraft.resources.ResourceLocation> out = new java.util.LinkedHashMap<>();
            for (String slot : tag.getAllKeys()) {
                net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(tag.getString(slot));
                try {
                    if (id != null) out.put(Integer.parseInt(slot), id);
                } catch (NumberFormatException ignored) {
                }
            }
            return out;
        }

        @Override
        public void set(net.minecraft.world.entity.player.Player player,
                        java.util.Map<Integer, net.minecraft.resources.ResourceLocation> bySlot, int poolSize) {
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            for (var entry : bySlot.entrySet()) {
                if (entry.getKey() < 1 || entry.getKey() > poolSize || entry.getValue() == null) continue;
                tag.putString(Integer.toString(entry.getKey()), entry.getValue().toString());
            }
            net.minecraft.nbt.CompoundTag root = com.aetherianartificer.pheno.marker.PlayerMarkers.root(player);
            root.put(KEY, tag);
            com.aetherianartificer.pheno.marker.PlayerMarkers.writeRoot(player, root);
        }
    };
    private static volatile LoadoutStore loadouts = PLAYER_DATA_LOADOUT;

    /** Replaces where loadouts live (a professions host keeps them on the active career). */
    public static void setLoadoutStore(LoadoutStore store) {
        loadouts = store == null ? PLAYER_DATA_LOADOUT : store;
    }

    public static LoadoutStore loadouts() {
        return loadouts;
    }

    private static final Map<String, java.util.function.Predicate<LivingEntity>> FLAGS = new ConcurrentHashMap<>();

    /**
     * A yes/no state a host tracks for an entity (for example {@code emoting} or {@code reacting} for
     * {@code pheno:movement}). Several sources for one key combine with or.
     */
    public static void registerFlag(String key, java.util.function.Predicate<LivingEntity> test) {
        FLAGS.merge(key, test, java.util.function.Predicate::or);
    }

    public static boolean flag(String key, LivingEntity entity) {
        java.util.function.Predicate<LivingEntity> test = FLAGS.get(key);
        return test != null && entity != null && test.test(entity);
    }

    /** Items a host lets an entity wear outside the vanilla slots (an accessory mod), by the body slot they sit on. */
    public interface WornSource {
        boolean anyWorn(LivingEntity entity, net.minecraft.world.entity.EquipmentSlot slot,
                        java.util.function.Predicate<net.minecraft.world.item.ItemStack> test);
    }

    private static final java.util.List<WornSource> WORN = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void registerWornSource(WornSource source) {
        if (source != null) WORN.add(source);
    }

    public static boolean wornElsewhere(LivingEntity entity, net.minecraft.world.entity.EquipmentSlot slot,
                                        java.util.function.Predicate<net.minecraft.world.item.ItemStack> test) {
        for (WornSource source : WORN) {
            if (source.anyWorn(entity, slot, test)) return true;
        }
        return false;
    }

    private static final Map<String, ToDoubleFunction<LivingEntity>> READINGS = new ConcurrentHashMap<>();

    /**
     * Supplies a numeric reading Pheno has no source for itself (hunger on a non-player, thirst,
     * energy, body or ambient temperature). The function returns NaN for entities it cannot answer.
     */
    public static void registerReading(String key, ToDoubleFunction<LivingEntity> reading) {
        READINGS.merge(key, reading, (a, b) -> e -> {
            double v = b.applyAsDouble(e);
            return Double.isNaN(v) ? a.applyAsDouble(e) : v;
        });
    }

    /** A reading from the registered sources, or NaN when none answers. */
    public static double reading(String key, LivingEntity entity) {
        ToDoubleFunction<LivingEntity> reading = READINGS.get(key);
        if (entity == null) return Double.NaN;
        double value = reading == null ? Double.NaN : reading.applyAsDouble(entity);
        return Double.isNaN(value) ? com.aetherianartificer.pheno.need.Needs.answer(key, entity) : value;
    }
}
