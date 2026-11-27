package com.aetherianartificer.pheno.api.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What a {@link Value} is read for. */
public interface ValueContext {

    /** The entity the value is about, or null (a value read at a block, or for a subject). */
    LivingEntity self();

    /** The counterpart, or null. */
    LivingEntity other();

    /** The power's bearer, or null. */
    LivingEntity origin();

    /** The level, or null for a subject. */
    Level level();

    /** Where it is read. Never null for a context in the world. */
    Vec3 pos();

    /** The block at {@link #pos()}. */
    BlockPos focusBlock();
}
