package com.aetherianartificer.pheno.power;

import java.util.List;

/**
 * Entity-local cache storage supplied by a LivingEntity mixin. Keeping the cache on
 * the entity makes its lifetime match the entity and avoids a global map retaining
 * unloaded entities.
 */
public interface PowerCacheAccess {

    List<Power> pheno$getCachedPowers(long gameTime, long sourceRevision);

    void pheno$setCachedPowers(long gameTime, long sourceRevision, List<Power> powers);

    long pheno$getCachedAbilityMask(long gameTime, long sourceRevision);

    void pheno$setCachedAbilityMask(long gameTime, long sourceRevision, long mask);

    void pheno$invalidatePowerCache();
}
