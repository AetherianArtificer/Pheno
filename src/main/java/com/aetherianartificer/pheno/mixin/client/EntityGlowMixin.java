package com.aetherianartificer.pheno.mixin.client;

import com.aetherianartificer.pheno.client.EntityGlowClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Outlines whatever this player's {@code pheno:glow} powers select, decided each frame so nothing is left on the entity. */
@Mixin(Minecraft.class)
public abstract class EntityGlowMixin {
    //? if neoforge {
    @Inject(method = "shouldEntityAppearGlowing(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"), cancellable = true)
    //?} else {
    /*@Inject(method = "m_91314_(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    *///?}
    private void pheno$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && EntityGlowClient.glows(entity)) cir.setReturnValue(true);
    }
}
