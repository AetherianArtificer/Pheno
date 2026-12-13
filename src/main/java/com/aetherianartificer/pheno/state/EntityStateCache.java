package com.aetherianartificer.pheno.state;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;

/**
 * One entity's slots for the state lookups that run every tick. {@code previous} and {@code due} hold the exact maps the
 * shared tables hold, tagged with the owner's UUID and the tables' epoch, so a removal or a UUID change sends the next
 * read back to the table.
 */
public final class EntityStateCache {
    long memoTime = Long.MIN_VALUE;
    @Nullable Map<ResourceLocation, EntityStates.Resolved> memo;

    @Nullable Map<ResourceLocation, EntityStates.Resolved> previous;
    @Nullable UUID previousOwner;
    long previousEpoch = -1;

    @Nullable Map<ResourceLocation, Long> due;
    @Nullable UUID dueOwner;
    long dueEpoch = -1;

    /** Supplied by a LivingEntity mixin, so the cache lives and dies with the entity. */
    public interface Access {
        EntityStateCache pheno$stateCache();
    }

    static @Nullable EntityStateCache of(LivingEntity entity) {
        return (Object) entity instanceof Access access ? access.pheno$stateCache() : null;
    }
}
