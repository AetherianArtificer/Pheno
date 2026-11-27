package com.aetherianartificer.pheno.mixin;

import com.aetherianartificer.pheno.hook.PowerHooks;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Pheno interception points on {@link Player}. The {@code exhaustion} modifier scales food
 * exhaustion (e.g. a big-appetite race draining hunger faster); there is no exhaustion event, so
 * this rescales the argument to {@code Player.causeFoodExhaustion} ({@code m_36399_} on 1.20.1).
 * Player-only; MCA villager hunger runs through Townstead's own system. All logic is in
 * {@link PowerHooks}.
 */
@Mixin(Player.class)
public abstract class PlayerPhenoMixin {

    //? if neoforge {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    //?} else {
    /*@ModifyVariable(method = "m_36399_", at = @At("HEAD"), argsOnly = true, remap = false)
    *///?}
    private float pheno$scaleExhaustion(float exhaustion) {
        return PowerHooks.exhaustion((Player) (Object) this, exhaustion);
    }
}
