package com.aetherianartificer.pheno.compat.townstead;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.PhenoHooks;
import com.aetherianartificer.pheno.compat.temperature.TemperatureMods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * Townstead's thermal model, read by reflection while Townstead is installed, so Pheno's readings are
 * the numbers Townstead shows: room air, ground heat and its climate (on every temperature mod,
 * outdoors included), what a villager feels, a villager's body temperature, and wetness.
 * Nothing here compiles against Townstead; a missing method leaves that reading to Pheno's own.
 */
public final class TownsteadTemperature implements TemperatureMods.Host {

    private static final String DATA = "com.aetherianartificer.townstead.temperature.TemperatureData";
    private static final String EXPOSURE = "com.aetherianartificer.townstead.temperature.ThermalExposure";
    private static final String VILLAGERS = "com.aetherianartificer.townstead.villager.TownsteadVillagers";

    private final @Nullable Method worldCelsius = find(DATA, "worldCelsius", ServerLevel.class, BlockPos.class);
    private final @Nullable Method ambientCelsius = find(DATA, "ambientCelsius", ServerLevel.class, BlockPos.class);
    private final @Nullable Method isWet = find(DATA, "isWet", LivingEntity.class);
    private final @Nullable Method exposureAt = findByArity(EXPOSURE, "at", 4);
    private final @Nullable Method activity = findByArity(EXPOSURE, "activity", 1);
    private final @Nullable Method exposureAmbient = find(EXPOSURE, "ambient");
    private final @Nullable Method villagerState = findByArity(VILLAGERS, "get", 1);
    private final @Nullable Method temperatureActive =
            find("com.aetherianartificer.townstead.TownsteadConfig", "temperatureActive");

    private TownsteadTemperature() {}

    /** Hands Pheno's temperature readings to Townstead's model. Call only while Townstead is installed. */
    public static void register() {
        TownsteadTemperature bridge = new TownsteadTemperature();
        TemperatureMods.setHost(bridge);
        PhenoHooks.registerReading("body_temperature", bridge::bodyCelsius);
        PhenoHooks.registerReading("wetness", entity -> bridge.wet(entity) ? 1 : 0);
        Pheno.LOGGER.info("[pheno] Townstead is installed; temperature readings come from its thermal model");
    }

    @Override
    public float ambientCelsius(ServerLevel level, BlockPos pos) {
        return number(ambientCelsius, level, pos);
    }

    @Override
    public float worldCelsius(ServerLevel level, BlockPos pos) {
        return number(worldCelsius, level, pos);
    }

    /** What a villager feels while Townstead's temperature runs: room air, radiant heat, wetness and work. */
    @Override
    public float feltCelsius(LivingEntity entity) {
        if (exposureAt == null || activity == null || exposureAmbient == null || !active()) return Float.NaN;
        if (!exposureAt.getParameterTypes()[1].isInstance(entity) || !(entity.level() instanceof ServerLevel level)) {
            return Float.NaN;
        }
        try {
            Object work = activity.invoke(null, entity);
            Object exposure = exposureAt.invoke(null, level, entity, entity.blockPosition(), work);
            return exposure == null ? Float.NaN : ((Number) exposureAmbient.invoke(exposure)).floatValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Float.NaN;
        }
    }

    /** A villager's body temperature in Celsius, or NaN for anyone Townstead does not track. */
    private double bodyCelsius(LivingEntity entity) {
        if (villagerState == null || !villagerState.getParameterTypes()[0].isInstance(entity)) return Double.NaN;
        try {
            Object needs = invokeNoArgs(villagerState.invoke(null, entity), "needs");
            if (needs == null || !Boolean.TRUE.equals(invokeNoArgs(needs, "hasBodyTemp"))) return Double.NaN;
            return ((Number) invokeNoArgs(needs, "bodyTempTenths")).intValue() / 10.0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Double.NaN;
        }
    }

    private boolean wet(LivingEntity entity) {
        if (isWet == null) return false;
        try {
            return Boolean.TRUE.equals(isWet.invoke(null, entity));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private boolean active() {
        try {
            return temperatureActive != null && Boolean.TRUE.equals(temperatureActive.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static float number(@Nullable Method method, ServerLevel level, BlockPos pos) {
        if (method == null) return Float.NaN;
        try {
            return method.invoke(null, level, pos) instanceof Number n ? n.floatValue() : Float.NaN;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Float.NaN;
        }
    }

    private static Object invokeNoArgs(Object target, String name) throws ReflectiveOperationException {
        if (target == null) return null;
        Method method = target.getClass().getMethod(name);
        method.trySetAccessible();
        return method.invoke(target);
    }

    private static @Nullable Method find(String owner, String name, Class<?>... params) {
        try {
            return Class.forName(owner).getMethod(name, params);
        } catch (ReflectiveOperationException | LinkageError e) {
            Pheno.LOGGER.warn("[pheno] Townstead {}.{} not found; that temperature reading uses Pheno's own", owner, name);
            return null;
        }
    }

    private static @Nullable Method findByArity(String owner, String name, int arity) {
        try {
            for (Method m : Class.forName(owner).getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == arity
                        && java.lang.reflect.Modifier.isStatic(m.getModifiers())) return m;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // fall through
        }
        Pheno.LOGGER.warn("[pheno] Townstead {}.{} not found; that temperature reading uses Pheno's own", owner, name);
        return null;
    }
}
