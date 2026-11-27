package com.aetherianartificer.pheno.sound;

import com.aetherianartificer.pheno.power.types.PreventSoundPowerType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server-side check for {@code prevent_sound} genes: does any expressed gene on the entity
 * suppress the given sound id? Called from the level-sound event listener.
 */
public final class PreventSounds {

    private PreventSounds() {}

    public static boolean shouldPrevent(LivingEntity entity, @Nullable ResourceLocation soundId) {
        if (entity == null || soundId == null) return false;
        List<PreventSoundPowerType.Instance> genes =
                com.aetherianartificer.pheno.power.Powers.componentsOf(entity, PreventSoundPowerType.Instance.class);
        for (PreventSoundPowerType.Instance gene : genes) {
            if (gene.sounds().contains(soundId)) return true;
        }
        return false;
    }
}
