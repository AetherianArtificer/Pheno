package com.aetherianartificer.pheno.api.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What an {@link Action} runs on. The {@code with} methods return a copy for running a child node elsewhere. */
public interface ActionContext {

    /** The entity acting. Never null. */
    LivingEntity entity();

    /** The counterpart in a two-entity trigger (who was hit, who gave the gift), or null. */
    LivingEntity other();

    /** The power's bearer, kept while {@code on} moves the focus to someone else. Never null. */
    LivingEntity origin();

    /** The entity's level. Never null. */
    Level level();

    /** The block an event happened at (the worked block, the clicked block), or null. */
    BlockPos focusBlock();

    /** Where an event happened, when that isn't where the entity stands (a projectile's impact), or null. */
    Vec3 at();

    /** Where effects land: {@link #at()} when set, else the entity's position. Never null. */
    Vec3 place();

    /** The item an event is about (a gift being handed over), or empty. It is the live stack. */
    ItemStack item();

    ActionContext withFocusBlock(BlockPos pos);

    ActionContext withAt(Vec3 place);

    ActionContext withItem(ItemStack stack);

    /** The same run, acting as {@code target} against {@code counterpart} (which may be null). */
    ActionContext retarget(LivingEntity target, LivingEntity counterpart);

    /** Marks this action as not done, so a sequence or {@code if} can react. */
    void fail();

    boolean succeeded();
}
