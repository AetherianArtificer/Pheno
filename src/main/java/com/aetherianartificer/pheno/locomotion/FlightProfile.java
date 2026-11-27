package com.aetherianartificer.pheno.locomotion;

import com.aetherianartificer.pheno.power.Power;
import com.aetherianartificer.pheno.power.Powers;
import com.aetherianartificer.pheno.ability.Ability;
import com.aetherianartificer.pheno.power.types.AbilityPowerType;
import com.aetherianartificer.pheno.power.types.ActiveAbilityPowerType;
import com.aetherianartificer.pheno.power.types.TriggerPowerType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A flier's resolved movement: which gene grants it, the style, and the cruise height.
 * Wings win over the {@code hover} ability when a bearer has both.
 *
 * @param power    the gene granting flight
 * @param style    explicit {@code style}, else inferred
 * @param explicit whether the gene named its style
 */
public record FlightProfile(Power power, Ability ability, FlightStyle style, double cruiseHeight, boolean explicit) {

    /** The bearer's flight profile, or null for a non-flier. Scans active genes; call at decision points, not every tick. */
    @Nullable
    public static FlightProfile of(LivingEntity entity) {
        Power hover = null;
        for (Power power : Powers.active(entity)) {
            if (!(power.component() instanceof AbilityPowerType.Instance ability) || !ability.usable(entity)) continue;
            if (ability.ability() == Ability.ELYTRA_FLIGHT) return resolve(entity, power, ability);
            if (ability.ability() == Ability.HOVER && hover == null) hover = power;
        }
        return hover == null ? null : resolve(entity, hover, (AbilityPowerType.Instance) hover.component());
    }

    private static FlightProfile resolve(LivingEntity entity, Power power, AbilityPowerType.Instance ability) {
        FlightStyle style = ability.style();
        boolean explicit = style != null;
        if (style == null) {
            style = ability.ability() == Ability.HOVER ? FlightStyle.DRIFT
                    : hasLiftAbility(entity) ? FlightStyle.FLAP : FlightStyle.GLIDE;
        }
        double cruise = Double.isNaN(ability.cruiseHeight()) ? style.cruiseHeight() : ability.cruiseHeight();
        return new FlightProfile(power, ability.ability(), style, cruise, explicit);
    }

    /** Whether the bearer has an active ability or AI trigger the AI may pump mid-flight for lift. */
    public static boolean hasLiftAbility(LivingEntity entity) {
        for (Power gene : Powers.active(entity)) {
            if (gene.component() instanceof ActiveAbilityPowerType.Instance active
                    && active.aiTrigger() == ActiveAbilityPowerType.AiTrigger.WHEN_FLYING) {
                return true;
            }
            if (gene.component() instanceof TriggerPowerType.Instance trigger
                    && trigger.trigger() == TriggerPowerType.Trigger.AI
                    && trigger.aiTrigger() == ActiveAbilityPowerType.AiTrigger.WHEN_FLYING) {
                return true;
            }
        }
        return false;
    }

    /** One line for debug reports. */
    public String describe() {
        return "style " + style.key() + (explicit ? "" : " (inferred)")
                + String.format(", cruise %.1f", cruiseHeight);
    }
}
