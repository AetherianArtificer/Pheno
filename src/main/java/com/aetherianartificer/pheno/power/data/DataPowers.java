package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.power.Power;
import com.aetherianartificer.pheno.power.PowerDefinitions;
import com.aetherianartificer.pheno.power.PowerSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Powers Pheno grants from data, with no host mod: the {@code power} files, and the
 * {@code power_grant} files that hand them to entities by type or tag and an optional condition.
 * Also the powers a command granted to one entity. This is a {@link PowerSource} and a
 * {@link PowerDefinitions.Catalog}.
 */
public final class DataPowers implements PowerSource, PowerDefinitions.Catalog {

    /** One grant file: these powers, for entities of these types or tags, while the condition holds. */
    public record Grant(ResourceLocation id, List<ResourceLocation> powers, Set<ResourceLocation> types,
                        List<TagKey<EntityType<?>>> tags, @Nullable Condition condition) {
        boolean targets(EntityType<?> type) {
            if (types.contains(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type))) return true;
            for (TagKey<EntityType<?>> tag : tags) {
                if (type.is(tag)) return true;
            }
            return false;
        }
    }

    public static final DataPowers INSTANCE = new DataPowers();

    private volatile Map<ResourceLocation, DataPower> filePowers = Map.of();
    private volatile Map<ResourceLocation, DataPower> inlinePowers = Map.of();
    private volatile Map<ResourceLocation, DataPower> powers = Map.of();
    private volatile List<Grant> grants = List.of();

    private DataPowers() {}

    /** The power files; grant-inline powers are kept apart, so the two loaders may apply in either order. */
    static synchronized void replacePowers(Map<ResourceLocation, DataPower> next) {
        INSTANCE.filePowers = Map.copyOf(next);
        INSTANCE.merge();
    }

    /** A reload's grants and the powers they declared inline. */
    static synchronized void replaceGrants(List<Grant> next, Map<ResourceLocation, DataPower> inline) {
        INSTANCE.grants = List.copyOf(next);
        INSTANCE.inlinePowers = Map.copyOf(inline);
        INSTANCE.merge();
    }

    private void merge() {
        Map<ResourceLocation, DataPower> merged = new LinkedHashMap<>(filePowers);
        merged.putAll(inlinePowers);
        powers = Map.copyOf(merged);
        com.aetherianartificer.pheno.power.Powers.dataReloaded();
    }

    public static Map<ResourceLocation, DataPower> powers() {
        return INSTANCE.powers;
    }

    public static @Nullable DataPower power(ResourceLocation id) {
        return INSTANCE.powers.get(id);
    }

    /** Whether any grant file names this entity's type; cheap enough for hot paths. */
    public static boolean targets(LivingEntity entity) {
        List<Grant> current = INSTANCE.grants;
        if (current.isEmpty()) return false;
        for (Grant grant : current) {
            if (grant.targets(entity.getType())) return true;
        }
        return false;
    }

    /** The data-power ids an entity carries now (grants whose condition holds, command grants), companions included. */
    public static List<ResourceLocation> activeIds(LivingEntity entity) {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        ConditionContext ctx = null;
        for (Grant grant : INSTANCE.grants) {
            if (!grant.targets(entity.getType())) continue;
            if (grant.condition() != null) {
                if (ctx == null) ctx = new ConditionContext(entity);
                if (!grant.condition().test(ctx)) continue;
            }
            ids.addAll(grant.powers());
        }
        ids.addAll(CommandGrants.granted(entity));
        List<ResourceLocation> out = new ArrayList<>();
        for (ResourceLocation id : ids) {
            DataPower power = INSTANCE.powers.get(id);
            if (power == null) continue;
            if (ctx == null) ctx = new ConditionContext(entity);
            if (!power.expression().test(ctx)) continue;
            out.add(id);
            out.addAll(power.companions());
        }
        return out;
    }

    // PowerSource

    @Override
    public boolean supports(LivingEntity entity) {
        if (entity.level().isClientSide) return ClientDataPowers.has(entity.getId());
        return targets(entity) || CommandGrants.has(entity);
    }

    @Override
    public void collect(LivingEntity entity, List<Power> out) {
        List<ResourceLocation> ids = entity.level().isClientSide ? ClientDataPowers.ids(entity.getId()) : activeIds(entity);
        for (ResourceLocation id : ids) {
            var component = entity.level().isClientSide ? ClientDataPowers.component(id) : componentOf(id);
            if (component != null) out.add(new Power(id, component));
        }
    }

    private static com.aetherianartificer.pheno.power.PowerComponent componentOf(ResourceLocation id) {
        DataPower power = INSTANCE.powers.get(id);
        return power == null ? null : power.component();
    }

    // Catalog

    @Override
    public @Nullable PowerDefinitions.Definition byId(ResourceLocation id) {
        DataPower power = INSTANCE.powers.get(id);
        return power == null ? null : power.definition();
    }

    @Override
    public @Nullable ResourceLocation parentOf(ResourceLocation id) {
        DataPower power = INSTANCE.powers.get(id);
        return power == null ? null : power.parent();
    }

    @Override
    public Iterable<PowerDefinitions.Definition> all() {
        List<PowerDefinitions.Definition> out = new ArrayList<>();
        for (DataPower power : INSTANCE.powers.values()) out.add(power.definition());
        return out;
    }

    static TagKey<EntityType<?>> entityTag(ResourceLocation id) {
        return TagKey.create(Registries.ENTITY_TYPE, id);
    }
}
