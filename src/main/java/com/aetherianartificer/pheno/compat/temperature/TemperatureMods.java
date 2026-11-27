package com.aetherianartificer.pheno.compat.temperature;

import com.aetherianartificer.pheno.data.Mods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * Air temperature in Celsius, read straight from the installed temperature mod: Legendary Survival
 * Overhaul, then Cold Sweat, then Tough As Nails (Townstead's automatic order). Without one there is
 * no temperature and readings are NaN. A host with its own climate model (rooms, ground heat) can
 * answer first.
 */
public final class TemperatureMods {

    /** A host's own air temperature model. */
    public interface Host {
        /** Air temperature at the position in Celsius, or NaN to leave it to the temperature mod. */
        float ambientCelsius(ServerLevel level, BlockPos pos);

        /**
         * The air temperature other readers see ({@code pheno:air_temperature}), which may differ from
         * the need-facing ambient (a host can report a vanilla biome reading while its temperature is
         * off). NaN to use {@link #ambientCelsius}.
         */
        default float worldCelsius(ServerLevel level, BlockPos pos) {
            return ambientCelsius(level, pos);
        }

        /** What the entity feels (after clothing, wetness, work), or NaN to use the air where it stands. */
        default float feltCelsius(LivingEntity entity) {
            return Float.NaN;
        }
    }

    private static volatile Host host;

    private TemperatureMods() {}

    public static void setHost(@Nullable Host model) {
        host = model;
    }

    /** Whether any temperature mod Pheno reads is installed. */
    public static boolean anyLoaded() {
        return Mods.isLoaded("legendarysurvivaloverhaul") || Mods.isLoaded("cold_sweat") || Mods.isLoaded("toughasnails");
    }

    public static float ambientCelsius(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) return Float.NaN;
        Host h = host;
        if (h != null) {
            float v = h.ambientCelsius(level, pos);
            if (Float.isFinite(v)) return v;
        }
        float v = Lso.ambient(level, pos);
        if (Float.isFinite(v)) return v;
        v = ColdSweat.ambient(level, pos);
        if (Float.isFinite(v)) return v;
        return ToughAsNails.ambient(level, pos);
    }

    /** The air temperature for {@code pheno:air_temperature}: the host's reading, else the temperature mod's. */
    public static float worldCelsius(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) return Float.NaN;
        Host h = host;
        if (h != null) {
            float v = h.worldCelsius(level, pos);
            if (Float.isFinite(v)) return v;
        }
        return ambientCelsius(level, pos);
    }

    public static float feltCelsius(LivingEntity entity) {
        Host h = host;
        if (h != null) {
            float v = h.feltCelsius(entity);
            if (Float.isFinite(v)) return v;
        }
        return entity.level() instanceof ServerLevel level ? ambientCelsius(level, entity.blockPosition()) : Float.NaN;
    }

    /** Legendary Survival Overhaul: {@code TemperatureUtil.getWorldTemperature(Level, BlockPos)}, already in degrees. */
    private static final class Lso {
        private static volatile boolean probed;
        private static Method worldTemperature;

        static float ambient(ServerLevel level, BlockPos pos) {
            if (!Mods.isLoaded("legendarysurvivaloverhaul")) return Float.NaN;
            if (!probed) {
                try {
                    worldTemperature = Class.forName("sfiomn.legendarysurvivaloverhaul.api.temperature.TemperatureUtil")
                            .getMethod("getWorldTemperature", Level.class, BlockPos.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    worldTemperature = null;
                }
                probed = true;
            }
            if (worldTemperature == null) return Float.NaN;
            try {
                return worldTemperature.invoke(null, level, pos) instanceof Number n ? n.floatValue() : Float.NaN;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Float.NaN;
            }
        }
    }

    /** Cold Sweat: {@code WorldHelper.getTemperatureAt}, in its own units, converted to Celsius. */
    private static final class ColdSweat {
        private static final double MC_UNIT_TO_CELSIUS = 25.0;
        private static volatile boolean probed;
        private static Method temperatureAt;
        private static Method convert;
        private static Object unitsMc;
        private static Object unitsC;

        static float ambient(ServerLevel level, BlockPos pos) {
            if (!Mods.isLoaded("cold_sweat")) return Float.NaN;
            if (!probed) probe();
            if (temperatureAt == null) return Float.NaN;
            try {
                if (!(temperatureAt.invoke(null, level, pos) instanceof Number n) || !Double.isFinite(n.doubleValue())) {
                    return Float.NaN;
                }
                double mc = n.doubleValue();
                if (convert != null && unitsMc != null && unitsC != null
                        && convert.invoke(null, mc, unitsMc, unitsC, true) instanceof Number c && Float.isFinite(c.floatValue())) {
                    return c.floatValue();
                }
                return (float) (mc * MC_UNIT_TO_CELSIUS);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Float.NaN;
            }
        }

        private static synchronized void probe() {
            if (probed) return;
            try {
                temperatureAt = Class.forName("com.momosoftworks.coldsweat.util.world.WorldHelper")
                        .getMethod("getTemperatureAt", Level.class, BlockPos.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                temperatureAt = null;
            }
            try {
                Class<?> temperature = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature");
                Class<?> units = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature$Units");
                convert = temperature.getMethod("convert", double.class, units, units, boolean.class);
                // Resolved by name: the enum's declaration order is F, C, MC.
                for (Object constant : units.getEnumConstants()) {
                    String name = ((Enum<?>) constant).name();
                    if (name.equals("MC")) unitsMc = constant;
                    if (name.equals("C")) unitsC = constant;
                }
            } catch (ReflectiveOperationException | LinkageError e) {
                convert = null;
            }
            probed = true;
        }
    }

    /** Tough As Nails: a temperature level, mapped to the same Celsius Townstead uses for each band. */
    private static final class ToughAsNails {
        private static volatile boolean probed;
        private static Method temperatureAtPos;

        static float ambient(ServerLevel level, BlockPos pos) {
            if (!Mods.isLoaded("toughasnails")) return Float.NaN;
            if (!probed) {
                try {
                    temperatureAtPos = Class.forName("toughasnails.api.temperature.TemperatureHelper")
                            .getMethod("getTemperatureAtPos", Level.class, BlockPos.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    temperatureAtPos = null;
                }
                probed = true;
            }
            if (temperatureAtPos == null) return Float.NaN;
            try {
                if (!(temperatureAtPos.invoke(null, level, pos) instanceof Enum<?> e)) return Float.NaN;
                return switch (e.name()) {
                    case "ICY" -> -10f;
                    case "COLD" -> 5f;
                    case "NEUTRAL" -> 20f;
                    case "WARM" -> 30f;
                    case "HOT" -> 40f;
                    default -> Float.NaN;
                };
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Float.NaN;
            }
        }
    }
}
