package com.aetherianartificer.pheno.api.v1;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A yes/no question about an item stack. {@code level} may be null when the stack is asked about on its own. */
@FunctionalInterface
public interface ItemCondition {

    boolean test(Level level, ItemStack stack);
}
