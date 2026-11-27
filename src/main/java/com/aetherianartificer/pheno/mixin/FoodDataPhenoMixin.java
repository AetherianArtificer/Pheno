package com.aetherianartificer.pheno.mixin;

import com.aetherianartificer.pheno.hook.PowerHooks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pheno interception points on {@link FoodData} ({@code food} modifier, holder-side). FoodData has
 * no back-reference to its player, so we cache it from {@code tick(Player)} (the way Apoli's
 * HungerManagerMixin caches from update) and rescale the nutrition argument to
 * {@code eat(int, float)} ({@code m_38707_} on 1.20.1). Players only; MCA villagers eat through
 * Townstead's {@code VillagerConsumptionManager}, which applies the same modifier directly. All
 * logic is in {@link PowerHooks}.
 */
@Mixin(FoodData.class)
public abstract class FoodDataPhenoMixin {

    @Unique private Player pheno$eater;

    //? if neoforge {
    @Inject(method = "tick", at = @At("HEAD"))
    //?} else {
    /*@Inject(method = "m_38710_", at = @At("HEAD"), remap = false)
    *///?}
    private void pheno$cacheEater(Player player, CallbackInfo ci) {
        pheno$eater = player;
    }

    //? if neoforge {
    @ModifyVariable(method = "eat(IF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    //?} else {
    /*@ModifyVariable(method = "m_38707_(IF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    *///?}
    private int pheno$scaleNutrition(int nutrition) {
        if (pheno$eater == null) return nutrition;
        return PowerHooks.food(pheno$eater, nutrition);
    }
}
