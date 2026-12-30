package com.aetherianartificer.pheno.need;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.PhenoNetwork;
import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionContext;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.hook.PowerHooks;
import com.aetherianartificer.pheno.selector.SelectorContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/** Values live in the entity's saved data, so they only move while it is loaded. */
public final class Needs {
    private static final String STORAGE_KEY = "pheno:needs";
    private static final String VALUE_KEY = "value";
    private static final String BAND_KEY = "band";
    private static final int INTERVAL = 20;

    private static volatile Map<ResourceLocation, NeedDefinition> definitions = Map.of();
    private static final Map<EntityType<?>, List<NeedDefinition>> BY_TYPE = new ConcurrentHashMap<>();
    private static final List<BiPredicate<LivingEntity, ResourceLocation>> SUPPRESSORS = new CopyOnWriteArrayList<>();
    private static final List<BandListener> BAND_LISTENERS = new CopyOnWriteArrayList<>();

    private static final Map<LivingEntity, Integer> LAST_SENT = new WeakHashMap<>();

    public record Reading(ResourceLocation id, double value, double min, double max, String band) {}

    @FunctionalInterface
    public interface BandListener {
        void changed(LivingEntity entity, ResourceLocation need, String from, String to);
    }

    private Needs() {}

    static void replaceDefinitions(Map<ResourceLocation, NeedDefinition> next) {
        definitions = Collections.unmodifiableMap(new LinkedHashMap<>(next));
        BY_TYPE.clear();
    }

    public static void clear() {
        LAST_SENT.clear();
    }

    // Tags are bound after definitions load.
    public static void tagsChanged() {
        BY_TYPE.clear();
    }

    public static Map<ResourceLocation, NeedDefinition> definitions() {
        return definitions;
    }

    public static void suppress(BiPredicate<LivingEntity, ResourceLocation> test) {
        if (test != null) SUPPRESSORS.add(test);
    }

    public static void onBandChange(BandListener listener) {
        if (listener != null) BAND_LISTENERS.add(listener);
    }

    private static List<NeedDefinition> forType(EntityType<?> type) {
        if (definitions.isEmpty()) return List.of();
        return BY_TYPE.computeIfAbsent(type, key -> {
            List<NeedDefinition> out = new ArrayList<>();
            for (NeedDefinition need : definitions.values()) {
                if (need.entities().stream().anyMatch(carrier -> matches(key, carrier))) out.add(need);
            }
            return List.copyOf(out);
        });
    }

    private static boolean matches(EntityType<?> type, NeedDefinition.Carrier carrier) {
        if (carrier.tag()) return type.is(TagKey.create(Registries.ENTITY_TYPE, carrier.id()));
        return carrier.id().equals(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    private static @Nullable NeedDefinition carried(LivingEntity entity, ResourceLocation id) {
        for (NeedDefinition need : forType(entity.getType())) {
            if (need.id().equals(id)) return carries(entity, need) ? need : null;
        }
        return null;
    }

    private static boolean carries(LivingEntity entity, NeedDefinition need) {
        for (BiPredicate<LivingEntity, ResourceLocation> test : SUPPRESSORS) {
            if (test.test(entity, need.id())) return false;
        }
        return need.condition() == null || need.condition().test(new ConditionContext(entity));
    }

    private static double amount(LivingEntity entity, NeedDefinition need) {
        if (need.value() != null) {
            double read = need.value().get(SelectorContext.of(new ConditionContext(entity)));
            return Double.isNaN(read) ? read : need.clamp(read);
        }
        CompoundTag tag = storage(entity).getCompound(need.id().toString());
        return tag.contains(VALUE_KEY, Tag.TAG_ANY_NUMERIC) ? need.clamp(tag.getDouble(VALUE_KEY)) : need.start();
    }

    private static CompoundTag storage(LivingEntity entity) {
        return entity.getPersistentData().getCompound(STORAGE_KEY);
    }

    private static Reading reading(NeedDefinition need, double amount) {
        return new Reading(need.id(), amount, need.min(), need.max(), bandName(need, amount));
    }

    private static String bandName(NeedDefinition need, double amount) {
        NeedDefinition.Band band = need.band(amount);
        return band == null ? "" : band.id();
    }

    public static List<Reading> of(LivingEntity entity) {
        if (entity.level().isClientSide) return NeedClientStore.get(entity.getId());
        List<NeedDefinition> needs = forType(entity.getType());
        if (needs.isEmpty()) return List.of();
        List<Reading> out = new ArrayList<>(needs.size());
        for (NeedDefinition need : needs) {
            if (!carries(entity, need)) continue;
            double amount = amount(entity, need);
            if (!Double.isNaN(amount)) out.add(reading(need, amount));
        }
        return out;
    }

    public static @Nullable Reading get(@Nullable LivingEntity entity, ResourceLocation id) {
        if (entity == null || id == null) return null;
        if (entity.level().isClientSide) {
            for (Reading reading : NeedClientStore.get(entity.getId())) if (reading.id().equals(id)) return reading;
            return null;
        }
        NeedDefinition need = carried(entity, id);
        if (need == null) return null;
        double amount = amount(entity, need);
        return Double.isNaN(amount) ? null : reading(need, amount);
    }

    /** False if the entity lacks the need or another mod keeps the number. */
    public static boolean set(LivingEntity entity, ResourceLocation id, double amount) {
        if (entity.level().isClientSide || !Double.isFinite(amount)) return false;
        NeedDefinition need = carried(entity, id);
        if (need == null || !need.stored()) return false;
        double next = need.clamp(amount);
        write(entity, need, next);
        settle(entity, need, next);
        return true;
    }

    public static boolean change(LivingEntity entity, ResourceLocation id, double delta) {
        Reading reading = entity.level().isClientSide ? null : get(entity, id);
        return reading != null && set(entity, id, reading.value() + delta);
    }

    public static double answer(String key, LivingEntity entity) {
        if (entity.level().isClientSide) return Double.NaN;
        for (NeedDefinition need : forType(entity.getType())) {
            if (key.equals(need.answers()) && carries(entity, need)) return amount(entity, need);
        }
        return Double.NaN;
    }

    /** {@code share} is of the whole range. */
    public static boolean restore(String key, LivingEntity entity, double share) {
        if (entity.level().isClientSide) return false;
        for (NeedDefinition need : forType(entity.getType())) {
            if (key.equals(need.answers()) && carries(entity, need)) {
                return change(entity, need.id(), share * (need.max() - need.min()));
            }
        }
        return false;
    }

    private static void write(LivingEntity entity, NeedDefinition need, double amount) {
        entry(entity, need).putDouble(VALUE_KEY, amount);
    }

    private static CompoundTag entry(LivingEntity entity, NeedDefinition need) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(STORAGE_KEY, Tag.TAG_COMPOUND)) data.put(STORAGE_KEY, new CompoundTag());
        CompoundTag storage = data.getCompound(STORAGE_KEY);
        String key = need.id().toString();
        if (!storage.contains(key, Tag.TAG_COMPOUND)) storage.put(key, new CompoundTag());
        return storage.getCompound(key);
    }

    private static void settle(LivingEntity entity, NeedDefinition need, double amount) {
        if (need.bands().isEmpty()) return;
        NeedDefinition.Band band = need.band(amount);
        CompoundTag tag = entry(entity, need);
        String before = tag.getString(BAND_KEY);
        if (before.equals(band.id())) return;
        tag.putString(BAND_KEY, band.id());
        if (before.isEmpty()) return;
        run(entity, need, band.onEnter());
        for (BandListener listener : BAND_LISTENERS) listener.changed(entity, need.id(), before, band.id());
    }

    private static void run(LivingEntity entity, NeedDefinition need, @Nullable Action action) {
        if (action == null) return;
        try {
            action.run(new ActionContext(entity));
        } catch (RuntimeException exception) {
            Pheno.LOGGER.warn("[pheno] An action of need {} failed on {}", need.id(), entity, exception);
        }
    }

    public static void tick(LivingEntity entity) {
        if (definitions.isEmpty() || (entity.tickCount + entity.getId()) % INTERVAL != 0 || !entity.isAlive()) return;
        List<NeedDefinition> needs = forType(entity.getType());
        if (needs.isEmpty()) return;
        for (NeedDefinition need : needs) {
            if (!carries(entity, need)) continue;
            double amount = amount(entity, need);
            if (Double.isNaN(amount)) continue;
            if (need.stored()) {
                double next = need.clamp(amount + perSecond(entity, need));
                if (next != amount || !entry(entity, need).contains(VALUE_KEY)) write(entity, need, next);
                amount = next;
            }
            settle(entity, need, amount);
            NeedDefinition.Band band = need.band(amount);
            if (band != null) run(entity, need, band.whileIn());
            if (!entity.isAlive()) return;
        }
        syncIfChanged(entity);
    }

    /** Catches up after a skipped night. */
    public static void pass(LivingEntity entity, double seconds) {
        if (seconds <= 0 || !entity.isAlive()) return;
        for (NeedDefinition need : forType(entity.getType())) {
            if (!need.stored() || !carries(entity, need)) continue;
            double next = need.clamp(amount(entity, need) + perSecond(entity, need) * seconds);
            write(entity, need, next);
            settle(entity, need, next);
        }
    }

    private static double perSecond(LivingEntity entity, NeedDefinition need) {
        double change = 0;
        // Powers scale the drain through pheno:modify_custom with the need's id.
        if (applies(entity, need.drain())) change -= PowerHooks.custom(entity, need.id(), (float) need.drain().perSecond());
        if (applies(entity, need.refill())) change += need.refill().perSecond();
        return change;
    }

    private static boolean applies(LivingEntity entity, @Nullable NeedDefinition.Change change) {
        if (change == null) return false;
        if (change.when() != null && !change.when().test(new ConditionContext(entity))) return false;
        return change.unless() == null || !change.unless().test(new ConditionContext(entity));
    }

    private static List<Reading> shown(LivingEntity entity) {
        List<Reading> out = new ArrayList<>();
        for (Reading reading : of(entity)) {
            NeedDefinition need = definitions.get(reading.id());
            if (need != null && need.synced()) out.add(reading);
        }
        return out;
    }

    /** Only sends changes of 1% or more. */
    private static void syncIfChanged(LivingEntity entity) {
        List<Reading> needs = shown(entity);
        int hash = 1;
        for (Reading need : needs) {
            hash = 31 * hash + need.id().hashCode();
            hash = 31 * hash + need.band().hashCode();
            hash = 31 * hash + (int) Math.round((need.value() - need.min()) / (need.max() - need.min()) * 100);
        }
        Integer sent = LAST_SENT.put(entity, hash);
        if (sent == null ? needs.isEmpty() : sent == hash) return;
        NeedsS2CPayload payload = new NeedsS2CPayload(entity.getId(), needs);
        PhenoNetwork.sendToTrackingEntity(entity, payload);
        if (entity instanceof ServerPlayer self) PhenoNetwork.sendToPlayer(self, payload);
    }

    public static void startTracking(ServerPlayer watcher, Entity target) {
        if (!(target instanceof LivingEntity living) || forType(living.getType()).isEmpty()) return;
        List<Reading> needs = shown(living);
        if (!needs.isEmpty()) PhenoNetwork.sendToPlayer(watcher, new NeedsS2CPayload(living.getId(), needs));
    }

    /** Kept when returning from the End, reset on death. */
    public static void onClone(Player original, Player replacement, boolean wasDeath) {
        CompoundTag data = original.getPersistentData();
        if (!wasDeath && data.contains(STORAGE_KEY, Tag.TAG_COMPOUND)) {
            replacement.getPersistentData().put(STORAGE_KEY, data.getCompound(STORAGE_KEY).copy());
        }
    }
}
