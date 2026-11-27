package com.aetherianartificer.pheno.mobsignore;

import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.power.types.MobsIgnorePowerType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server-side enforcement of {@code mobs_ignore} genes. Resolves the prospective
 * target's expressed genes and, for each, checks the optional mob and relationship
 * conditions. Called from the change-target event to veto a mob locking onto the bearer.
 */
public final class MobsIgnore {

    private MobsIgnore() {}

    /** Whether {@code mob} should ignore {@code target} (the prospective victim). */
    public static boolean shouldIgnore(LivingEntity mob, @Nullable LivingEntity target) {
        if (mob == null || target == null || mob.level().isClientSide) return false;
        List<MobsIgnorePowerType.Instance> genes =
                com.aetherianartificer.pheno.power.Powers.componentsOf(target, MobsIgnorePowerType.Instance.class);
        if (genes.isEmpty()) return false;
        ConditionContext mobCtx = null;
        for (MobsIgnorePowerType.Instance gene : genes) {
            if (gene.mobCondition() != null) {
                if (mobCtx == null) mobCtx = new ConditionContext(mob);
                if (!gene.mobCondition().test(mobCtx)) continue;
            }
            if (gene.biEntityCondition() != null && !gene.biEntityCondition().test(mob, target)) continue;
            return true;
        }
        return false;
    }
}
