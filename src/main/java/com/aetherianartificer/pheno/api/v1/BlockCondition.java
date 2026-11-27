package com.aetherianartificer.pheno.api.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** A yes/no question about a block. */
@FunctionalInterface
public interface BlockCondition {

    boolean test(Level level, BlockPos pos);
}
