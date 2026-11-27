package com.aetherianartificer.pheno.api.v1;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What an {@link ItemAction} runs on. */
public interface ItemActionContext {

    /** The live stack. Changing it changes what the holder has. */
    ItemStack stack();

    /** Who holds it, or null. */
    LivingEntity holder();
}
