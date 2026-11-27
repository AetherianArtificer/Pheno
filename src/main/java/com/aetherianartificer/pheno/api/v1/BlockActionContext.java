package com.aetherianartificer.pheno.api.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What a {@link BlockAction} runs on. Block actions run on the server only. */
public interface BlockActionContext {

    ServerLevel level();

    BlockPos pos();

    /** The entity the action is done for (credited as the breaker, whose inventory holds the tool), or null. */
    LivingEntity cause();

    /** An item a recipe or job handed the action under a role name (such as {@code "tool"}), or empty. */
    ItemStack itemRole(String role);

    /** Hands back the item under {@code role}, changed (a mop now wet, a broom worn), so the job keeps it. */
    void setItemRole(String role, ItemStack stack);

    /** The same run, at another block. */
    BlockActionContext at(BlockPos pos);

    /** Marks this action as having done nothing. */
    void fail();

    boolean succeeded();
}
