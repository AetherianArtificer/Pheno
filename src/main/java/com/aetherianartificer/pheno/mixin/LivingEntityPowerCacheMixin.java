package com.aetherianartificer.pheno.mixin;

import com.aetherianartificer.pheno.power.Power;
import com.aetherianartificer.pheno.power.PowerCacheAccess;
import com.aetherianartificer.pheno.state.EntityStateCache;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

/** Entity-owned caches: one game tick of resolved powers and active abilities, and the entity state lookups. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPowerCacheMixin implements PowerCacheAccess, EntityStateCache.Access {

    @Unique private long pheno$powerTick = Long.MIN_VALUE;
    @Unique private long pheno$powerRevision = Long.MIN_VALUE;
    @Unique private List<Power> pheno$powers;
    @Unique private long pheno$abilityTick = Long.MIN_VALUE;
    @Unique private long pheno$abilityRevision = Long.MIN_VALUE;
    @Unique private long pheno$abilityMask;
    @Unique private EntityStateCache pheno$stateCache;

    @Override
    public EntityStateCache pheno$stateCache() {
        EntityStateCache cache = pheno$stateCache;
        if (cache == null) pheno$stateCache = cache = new EntityStateCache();
        return cache;
    }

    @Override
    public List<Power> pheno$getCachedPowers(long gameTime, long sourceRevision) {
        return pheno$powerTick == gameTime && pheno$powerRevision == sourceRevision
                ? pheno$powers : null;
    }

    @Override
    public void pheno$setCachedPowers(long gameTime, long sourceRevision, List<Power> powers) {
        pheno$powerTick = gameTime;
        pheno$powerRevision = sourceRevision;
        pheno$powers = powers;
    }

    @Override
    public long pheno$getCachedAbilityMask(long gameTime, long sourceRevision) {
        return pheno$abilityTick == gameTime && pheno$abilityRevision == sourceRevision
                ? pheno$abilityMask : Long.MIN_VALUE;
    }

    @Override
    public void pheno$setCachedAbilityMask(long gameTime, long sourceRevision, long mask) {
        pheno$abilityTick = gameTime;
        pheno$abilityRevision = sourceRevision;
        pheno$abilityMask = mask;
    }

    @Override
    public void pheno$invalidatePowerCache() {
        pheno$powerTick = Long.MIN_VALUE;
        pheno$abilityTick = Long.MIN_VALUE;
        pheno$powers = null;
    }
}
