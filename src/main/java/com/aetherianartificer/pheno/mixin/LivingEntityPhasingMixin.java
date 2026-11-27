package com.aetherianartificer.pheno.mixin;

import com.aetherianartificer.pheno.ability.Phasing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies {@code phasing} (noclip) around the physics tick: HEAD toggles
 * {@code noPhysics} before {@code aiStep} runs {@code travel}/{@code move}, TAIL hands
 * the local player vertical flight (gravity would drop a noclipping player through the
 * floor). Runs both sides of {@code aiStep}; {@code Phasing} resolves state per side so
 * client prediction matches the server. Parity: same hook both branches (SRG on Forge).
 */
@Mixin(net.minecraft.world.entity.LivingEntity.class)
public abstract class LivingEntityPhasingMixin {

    //? if neoforge {
    @Inject(method = "aiStep", at = @At("HEAD"))
    //?} else {
    /*@Inject(method = "m_8107_", at = @At("HEAD"), remap = false)
    *///?}
    private void pheno$phasingPre(CallbackInfo ci) {
        Phasing.preTick((net.minecraft.world.entity.LivingEntity) (Object) this);
    }

    //? if neoforge {
    @Inject(method = "aiStep", at = @At("TAIL"))
    //?} else {
    /*@Inject(method = "m_8107_", at = @At("TAIL"), remap = false)
    *///?}
    private void pheno$phasingPost(CallbackInfo ci) {
        net.minecraft.world.entity.LivingEntity self = (net.minecraft.world.entity.LivingEntity) (Object) this;
        Phasing.postTick(self);
        // Drift floats the local player; villagers drift through their pilot instead.
        if (self.level().isClientSide && self instanceof net.minecraft.world.entity.player.Player) {
            com.aetherianartificer.pheno.client.ClientDrift.afterTravel(self);
        }
        // Fish-style players swim freely under water; villagers swim through their pilot.
        com.aetherianartificer.pheno.locomotion.SwimPhysics.afterTravel(self);
        com.aetherianartificer.pheno.locomotion.ParachutePhysics.afterTravel(self);
    }
}
