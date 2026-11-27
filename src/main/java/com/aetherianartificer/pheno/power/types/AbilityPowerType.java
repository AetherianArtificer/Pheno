package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.ability.Ability;
import com.aetherianartificer.pheno.locomotion.FlightStyle;
import com.aetherianartificer.pheno.locomotion.FallStyle;
import com.aetherianartificer.pheno.locomotion.SwimStyle;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/**
 * Grants an innate {@link Ability} (climbing, fire immunity, night vision, …).
 * {@code mode} is {@code passive} (always on, optionally gated by a {@link Condition})
 * or {@code toggle} (the player flips it on/off with an Root Ability key — a toggle
 * binds to a {@code slot}, shared with active abilities; omit for auto-assignment).
 * A toggle's {@code default} is {@code off} (a deployed thing, like wings) or {@code on}
 * (an innate sense the bearer can suppress, like darkvision); reload restores the
 * default. Applied each tick by {@code PowerTicker}.
 *
 * <p>Flight abilities ({@code elytra_flight}, {@code hover}) also take a {@code style}
 * ({@link FlightStyle}: glide, flap, soar, hover on wings; hover or drift on {@code hover})
 * and a {@code cruise_height} in blocks above the terrain. Water abilities
 * ({@code swimming}, {@code water_breathing}) take a {@code style} too ({@link SwimStyle}:
 * paddle, dive or fish). All optional; the AI infers the style when it is absent.</p>
 *
 * <p>JSON: {@code { "type":"pheno:ability", "ability":"night_vision",
 * "mode":"toggle", "default":"on" }}</p>
 */
public final class AbilityPowerType implements PowerType {

    public static final String KEY = "pheno:ability";
    private static final Logger LOGGER = LoggerFactory.getLogger(Pheno.MOD_ID + "/AbilityGene");

    public enum Mode { PASSIVE, TOGGLE }

    /**
     * @param style        flight style, on flight abilities
     * @param swimStyle    swim style, on water abilities
     * @param fallStyle    fall style, on {@code slow_fall}
     * @param cruiseHeight NaN when the gene leaves it to the style
     */
    public record Instance(Ability ability, @Nullable Condition condition, Mode mode, int slot,
                           boolean defaultOn, @Nullable FlightStyle style, float cruiseHeight,
                           @Nullable SwimStyle swimStyle, @Nullable FallStyle fallStyle, String needsPart)
            implements PowerComponent {
        @Override public String typeKey() { return KEY; }

        /** Whether this body can use the ability now. A toggle's own state is separate. */
        public boolean usable(LivingEntity entity) {
            if (com.aetherianartificer.pheno.PhenoHooks.partLost(entity, needsPart)) return false;
            return condition == null || condition.test(new ConditionContext(entity));
        }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        Ability ability = Ability.byKey(GsonHelper.getAsString(json, "ability", ""));
        if (ability == null) return null;
        Condition condition = json.has("condition") ? Conditions.parse(json.get("condition")) : null;
        Mode mode = "toggle".equalsIgnoreCase(GsonHelper.getAsString(json, "mode", "passive"))
                ? Mode.TOGGLE : Mode.PASSIVE;
        int slot = GsonHelper.getAsInt(json, "slot", 0);
        String rawDefault = GsonHelper.getAsString(json, "default", "off");
        boolean defaultOn = "on".equalsIgnoreCase(rawDefault) || "true".equalsIgnoreCase(rawDefault);
        FlightStyle style = null;
        SwimStyle swimStyle = null;
        FallStyle fallStyle = null;
        if (json.has("style")) {
            String rawStyle = GsonHelper.getAsString(json, "style", "");
            if (SwimStyle.appliesTo(ability)) {
                swimStyle = SwimStyle.byKey(rawStyle);
            } else if (FallStyle.appliesTo(ability)) {
                fallStyle = FallStyle.byKey(rawStyle);
            } else {
                style = FlightStyle.byKey(rawStyle);
                if (style != null && !style.allowedOn(ability)) style = null;
            }
            if (style == null && swimStyle == null && fallStyle == null) {
                LOGGER.warn("Style '{}' does not apply to ability '{}'; the style will be inferred", rawStyle, ability.key());
            }
        }
        float cruiseHeight = json.has("cruise_height")
                ? Math.max(0.25f, Math.min(64f, GsonHelper.getAsFloat(json, "cruise_height", 0f)))
                : Float.NaN;
        return new Instance(ability, condition, mode, slot, defaultOn, style, cruiseHeight, swimStyle, fallStyle,
                GsonHelper.getAsString(json, "needs_part", ""));
    }
}
