package com.aetherianartificer.pheno.compat.temperature;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.data.Mods;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Warms or cools a player through the temperature mod that owns their body temperature, in the same
 * order as the readings: Legendary Survival Overhaul, then Cold Sweat, then Tough As Nails. The mods
 * disagree about what a nudge is, so each gets its own idiom:
 * <ul>
 *   <li>Cold Sweat stores a body temperature: an instant change goes on its {@code CORE} trait and
 *   decays by itself, and a lasting one becomes an expiring modifier on {@code BASE}.</li>
 *   <li>Legendary Survival Overhaul keeps a keyed offset that holds until changed, so Pheno sets it
 *   and clears it when the influence runs out.</li>
 *   <li>Tough As Nails derives the level every evaluation, so Pheno registers a player modifier that
 *   reads the live influence.</li>
 * </ul>
 * A new influence replaces the last one, so a repeating source does not stack.
 */
public final class PlayerWarmth {

    private static final int DEFAULT_INFLUENCE_TICKS = 200;
    private static final int TAN_DEFAULT_CHANGE_DELAY = 125;
    private static final float CELSIUS_PER_TAN_STEP = 8f;
    private static final double CS_UNIT_TO_CELSIUS = 25.0;
    private static final String CS_MARKER = "pheno_influence";
    private static final UUID LSO_ID = UUID.nameUUIDFromBytes("pheno:thermal_influence".getBytes(StandardCharsets.UTF_8));

    private record Offset(float celsius, long expiresAt) {}

    private static final Map<UUID, Offset> OFFSETS = new ConcurrentHashMap<>();

    private PlayerWarmth() {}

    /** Hooks into the temperature mods that need it. Call once from common setup. */
    public static void register() {
        if (Mods.isLoaded("toughasnails")) Tan.register();
    }

    public static boolean adjust(Player player, float celsius, int durationTicks) {
        if (player == null || player.level().isClientSide || celsius == 0f) return false;
        if (Mods.isLoaded("legendarysurvivaloverhaul") && Lso.ready()) {
            set(player, celsius, durationTicks > 0 ? durationTicks : DEFAULT_INFLUENCE_TICKS);
            return Lso.apply(player, celsius);
        }
        if (Mods.isLoaded("cold_sweat") && Cs.ready()) return Cs.adjust(player, celsius, durationTicks);
        if (Mods.isLoaded("toughasnails") && Tan.registered) {
            int requested = durationTicks > 0 ? durationTicks : DEFAULT_INFLUENCE_TICKS;
            // An influence shorter than TAN's step delay would expire before the level moved at all.
            set(player, celsius, Math.max(requested, Tan.changeDelay()));
            return true;
        }
        return false;
    }

    /** Ends influences that ran out. Call from each player's server tick. */
    public static void tick(Player player) {
        Offset offset = OFFSETS.get(player.getUUID());
        if (offset == null || player.level().getGameTime() < offset.expiresAt()) return;
        if (!OFFSETS.remove(player.getUUID(), offset)) return;
        if (Mods.isLoaded("legendarysurvivaloverhaul") && Lso.ready()) Lso.apply(player, 0f);
    }

    public static void forget(UUID player) {
        OFFSETS.remove(player);
    }

    public static void clear() {
        OFFSETS.clear();
    }

    static float live(Player player) {
        Offset offset = OFFSETS.get(player.getUUID());
        if (offset == null) return 0f;
        return player.level().getGameTime() >= offset.expiresAt() ? 0f : offset.celsius();
    }

    private static void set(Player player, float celsius, int durationTicks) {
        OFFSETS.put(player.getUUID(), new Offset(celsius, player.level().getGameTime() + durationTicks));
    }

    /** Legendary Survival Overhaul: {@code TemperatureUtil.addTemperatureModifier(Player, double, UUID)}. */
    private static final class Lso {
        private static volatile boolean probed;
        private static @Nullable Method addModifier;

        static boolean ready() {
            if (!probed) {
                try {
                    addModifier = Class.forName("sfiomn.legendarysurvivaloverhaul.api.temperature.TemperatureUtil")
                            .getMethod("addTemperatureModifier", Player.class, double.class, UUID.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    addModifier = null;
                }
                probed = true;
            }
            return addModifier != null;
        }

        static boolean apply(Player player, float celsius) {
            try {
                addModifier.invoke(null, player, (double) celsius, LSO_ID);
                return true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
    }

    /** Cold Sweat: {@code Temperature.add} on {@code CORE}, or an expiring {@code SimpleTempModifier} on {@code BASE}. */
    private static final class Cs {
        private static volatile boolean probed;
        private static Method add, addModifier, modifierNbt, expires, convert;
        private static java.lang.reflect.Constructor<?> simple;
        private static Object core, base, opAdd, placement, unitsC, unitsMc;

        static synchronized boolean ready() {
            if (probed) return add != null;
            probed = true;
            try {
                Class<?> temperature = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature");
                Class<?> trait = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature$Trait");
                Class<?> units = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature$Units");
                convert = temperature.getMethod("convert", double.class, units, units, boolean.class);
                for (Object c : units.getEnumConstants()) {
                    if (((Enum<?>) c).name().equals("C")) unitsC = c;
                    if (((Enum<?>) c).name().equals("MC")) unitsMc = c;
                }
                add = temperature.getMethod("add", LivingEntity.class, trait, double.class);
                for (Object c : trait.getEnumConstants()) {
                    if (((Enum<?>) c).name().equals("CORE")) core = c;
                    if (((Enum<?>) c).name().equals("BASE")) base = c;
                }
                Class<?> modifier = Class.forName("com.momosoftworks.coldsweat.api.temperature.modifier.TempModifier");
                Class<?> place = Class.forName("com.momosoftworks.coldsweat.api.util.placement.Placement");
                Class<?> mode = Class.forName("com.momosoftworks.coldsweat.api.util.placement.Mode");
                Class<?> order = Class.forName("com.momosoftworks.coldsweat.api.util.placement.Order");
                addModifier = temperature.getMethod("addModifier", LivingEntity.class, modifier, trait, place);
                modifierNbt = modifier.getMethod("getNBT");
                expires = modifier.getMethod("expires", int.class);
                Class<?> simpleClass = Class.forName("com.momosoftworks.coldsweat.api.temperature.modifier.SimpleTempModifier");
                Class<?> operation = Class.forName("com.momosoftworks.coldsweat.api.temperature.modifier.SimpleTempModifier$Operation");
                simple = simpleClass.getConstructor(double.class, operation);
                for (Object c : operation.getEnumConstants()) {
                    if (((Enum<?>) c).name().equals("ADD")) opAdd = c;
                }
                // Replace only a modifier Pheno placed, never a data pack's own simple modifier.
                Object replace = null, first = null;
                for (Object c : mode.getEnumConstants()) if (((Enum<?>) c).name().equals("REPLACE")) replace = c;
                for (Object c : order.getEnumConstants()) if (((Enum<?>) c).name().equals("FIRST")) first = c;
                java.util.function.Predicate<Object> ours = candidate -> {
                    try {
                        return ((CompoundTag) modifierNbt.invoke(candidate)).getBoolean(CS_MARKER);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        return false;
                    }
                };
                Object replaceOurs = place.getMethod("of", mode, order, java.util.function.Predicate.class)
                        .invoke(null, replace, first, ours);
                placement = place.getMethod("orElse", place).invoke(replaceOurs, place.getField("LAST").get(null));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                Pheno.LOGGER.warn("[pheno] Cold Sweat body temperature API not found; pheno:warm and pheno:cool skip players");
                add = null;
            }
            return add != null;
        }

        static boolean adjust(Player player, float celsius, int durationTicks) {
            try {
                double units = units(celsius);
                if (durationTicks <= 0) {
                    if (core == null) return false;
                    add.invoke(null, player, core, units);
                    return true;
                }
                if (addModifier == null || simple == null || opAdd == null || base == null || placement == null) return false;
                Object modifier = simple.newInstance(units, opAdd);
                ((CompoundTag) modifierNbt.invoke(modifier)).putBoolean(CS_MARKER, true);
                expires.invoke(modifier, durationTicks);
                addModifier.invoke(null, player, modifier, base, placement);
                return true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }

        /** A change, not a reading: converted without the zero point. */
        private static double units(float celsius) throws ReflectiveOperationException {
            if (convert != null && unitsC != null && unitsMc != null
                    && convert.invoke(null, (double) celsius, unitsC, unitsMc, false) instanceof Number n) {
                return n.doubleValue();
            }
            return celsius / CS_UNIT_TO_CELSIUS;
        }
    }

    /** Tough As Nails: a registered {@code IPlayerTemperatureModifier} that moves the level while an influence lasts. */
    private static final class Tan {
        private static volatile boolean registered;
        private static volatile int changeDelay = -1;

        static void register() {
            try {
                Class<?> helper = Class.forName("toughasnails.api.temperature.TemperatureHelper");
                Class<?> modifier = Class.forName("toughasnails.api.temperature.IPlayerTemperatureModifier");
                Class<?> level = Class.forName("toughasnails.api.temperature.TemperatureLevel");
                Method increment = level.getMethod("increment", int.class);
                Object proxy = Proxy.newProxyInstance(modifier.getClassLoader(), new Class<?>[]{modifier}, (self, method, args) -> {
                    if ("modify".equals(method.getName()) && args != null && args.length == 2 && args[0] instanceof Player player) {
                        float offset = live(player);
                        if (offset == 0f) return args[1];
                        int steps = Math.round(offset / CELSIUS_PER_TAN_STEP);
                        // A nudge always moves at least one step, or a small warming would do nothing.
                        if (steps == 0) steps = offset > 0 ? 1 : -1;
                        return increment.invoke(args[1], steps);
                    }
                    return switch (method.getName()) {
                        case "toString" -> "PhenoThermalInfluence";
                        case "hashCode" -> System.identityHashCode(self);
                        case "equals" -> self == args[0];
                        default -> null;
                    };
                });
                helper.getMethod("registerPlayerTemperatureModifier", modifier).invoke(null, proxy);
                registered = true;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                Pheno.LOGGER.warn("[pheno] Tough As Nails player modifier hook not available; pheno:warm and pheno:cool skip players");
            }
        }

        static int changeDelay() {
            if (changeDelay < 0) {
                int value;
                try {
                    Object config = Class.forName("toughasnails.init.ModConfig").getField("temperature").get(null);
                    value = config.getClass().getField("playerTemperatureChangeDelay").getInt(config);
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    value = TAN_DEFAULT_CHANGE_DELAY;
                }
                changeDelay = value > 0 ? value : TAN_DEFAULT_CHANGE_DELAY;
            }
            return changeDelay;
        }
    }
}
