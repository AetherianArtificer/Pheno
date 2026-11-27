package com.aetherianartificer.pheno.api.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What a {@link Condition} is asked about. */
public interface ConditionContext {

    /** The entity asked about, or null for a subject (see {@link #isSubject()}). */
    LivingEntity entity();

    /** The counterpart in a two-entity question, or null. */
    LivingEntity other();

    /** The power's bearer, or null. */
    LivingEntity origin();

    /** The entity's level, or null for a subject. */
    Level level();

    /** Where the question is asked: the entity's block, or the block it is probed at. Null for a subject. */
    BlockPos pos();

    /** The item asked about (a gift being offered), or empty. */
    ItemStack item();

    /** True when this asks about someone not in the world, who has no entity. */
    boolean isSubject();

    /** The same question, asked as if the entity stood at {@code pos}. */
    ConditionContext at(BlockPos pos);

    /** The same question, asked about {@code stack}. */
    ConditionContext withItem(ItemStack stack);
}
