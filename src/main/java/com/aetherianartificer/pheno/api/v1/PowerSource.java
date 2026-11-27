package com.aetherianartificer.pheno.api.v1;

import net.minecraft.world.entity.LivingEntity;

/**
 * Powers an entity has for a mod's own reasons. Pheno asks again whenever the entity's powers are gathered, which is
 * after {@link Powers#invalidate} and on its own schedule; answer from state the mod already keeps, cheaply.
 */
public interface PowerSource {

    /** Whether this source ever gives {@code entity} anything; false skips it. */
    default boolean supports(LivingEntity entity) {
        return true;
    }

    void collect(LivingEntity entity, PowerSink out);
}
