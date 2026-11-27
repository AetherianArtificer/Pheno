package com.aetherianartificer.pheno.mixin;

import com.aetherianartificer.pheno.action.ItemRetrievals;
import com.aetherianartificer.pheno.action.Leaps;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingFieldAbilitiesMixin {
    //? if neoforge {
    @Inject(method = "tick", at = @At("TAIL"))
    //?} else {
    /*@Inject(method = "m_8119_", remap = false, at = @At("TAIL"))
    *///?}
    private void pheno$fieldAbilities(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity)(Object)this;
        if (!entity.level().isClientSide) {
            Leaps.tick(entity);
            ItemRetrievals.tick(entity);
            com.aetherianartificer.pheno.combat.Dashes.tick(entity);
            com.aetherianartificer.pheno.combat.Casts.tick(entity);
            com.aetherianartificer.pheno.combat.Wards.tick(entity);
            com.aetherianartificer.pheno.combat.Guards.tick(entity);
            com.aetherianartificer.pheno.combat.Fears.tick(entity);
            com.aetherianartificer.pheno.combat.Minions.tick(entity);
        }
    }

    //? if neoforge {
    @ModifyVariable(method = "causeFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    //?} else {
    /*@ModifyVariable(method = "m_142535_", remap = false, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    *///?}
    private float pheno$leapLanding(float distance) {
        return Leaps.landingDistance((LivingEntity)(Object)this, distance);
    }
}
