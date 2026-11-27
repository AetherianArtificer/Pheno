package com.aetherianartificer.pheno.api.v1;

import net.minecraft.world.entity.LivingEntity;

/** A yes/no question about two entities: the one acting and the one it acts on. */
@FunctionalInterface
public interface BiEntityCondition {

    boolean test(LivingEntity actor, LivingEntity target);
}
