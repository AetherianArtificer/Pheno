package com.aetherianartificer.pheno.client;

import com.aetherianartificer.pheno.ability.Ability;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.locomotion.FallStyle;
import com.aetherianartificer.pheno.locomotion.FlightStyle;
import com.aetherianartificer.pheno.locomotion.SwimStyle;
import com.aetherianartificer.pheno.power.Power;
import com.aetherianartificer.pheno.power.Powers;
import com.aetherianartificer.pheno.power.types.AbilityPowerType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What the client predicts about an entity's powers: movement abilities the controlling client
 * must apply locally, innate tools (dig speed is client-paced), toggles and embodiment. The default
 * view reads the client-side {@link Powers} facade, so it works for any host that registers a
 * client-capable power source. A host with its own synced catalog can install a view instead.
 */
public final class ClientPowers {

    /** The client-side questions; every method has the generic answer as its default. */
    public interface View {
        default boolean isActive(LivingEntity entity, Ability ability) {
            return activeAbility(entity, ability) != null;
        }

        default boolean swimsLikeFish(LivingEntity entity) {
            for (Ability water : new Ability[]{Ability.WATER_BREATHING, Ability.SWIMMING}) {
                AbilityPowerType.Instance a = activeAbility(entity, water);
                if (a != null && a.swimStyle() == SwimStyle.FISH) return true;
            }
            return false;
        }

        default boolean drifts(LivingEntity entity) {
            AbilityPowerType.Instance a = activeAbility(entity, Ability.HOVER);
            return a != null && (a.style() == null || a.style() == FlightStyle.DRIFT);
        }

        @Nullable
        default FallStyle fallStyle(LivingEntity entity) {
            AbilityPowerType.Instance a = activeAbility(entity, Ability.SLOW_FALL);
            return a == null ? null : a.fallStyle();
        }

        default boolean isToggled(int entityId, String powerId) {
            return ClientToggles.isToggled(entityId, powerId);
        }

        /** Whether the entity is drawn in the body its powers describe (a host may render players plainly). */
        default boolean expresses(LivingEntity entity) {
            return true;
        }

        default boolean allowsHarvest(Player player, BlockState state) {
            return com.aetherianartificer.pheno.harvest.InnateTool.computeAllowsHarvest(player, state);
        }

        default float breakSpeed(Player player, BlockState state, float current) {
            return com.aetherianartificer.pheno.harvest.InnateTool.computeBreakSpeed(player, state, current);
        }

        /** Fluids the entity's buoyancy powers nullify. */
        default java.util.List<net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid>> ignoredFluids(LivingEntity entity) {
            return com.aetherianartificer.pheno.apply.Buoyancy.serverFluids(entity);
        }

        /** Whether the entity's stuck-immunity powers cover this block. */
        default boolean stuckImmune(LivingEntity entity, BlockState state) {
            return com.aetherianartificer.pheno.apply.StuckImmunity.computeCovers(entity, state);
        }
    }

    private static final View DEFAULT = new View() {};
    private static volatile View view = DEFAULT;

    private ClientPowers() {}

    public static void setView(@Nullable View replacement) {
        view = replacement == null ? DEFAULT : replacement;
    }

    public static View view() {
        return view;
    }

    public static boolean isLocalPlayer(LivingEntity entity) {
        return entity == Minecraft.getInstance().player;
    }

    /** The first active (passive, or toggled on) ability power of this kind the entity carries. */
    @Nullable
    static AbilityPowerType.Instance activeAbility(LivingEntity entity, Ability ability) {
        ConditionContext ctx = null;
        for (Power power : Powers.active(entity)) {
            if (!(power.component() instanceof AbilityPowerType.Instance a) || a.ability() != ability) continue;
            if (com.aetherianartificer.pheno.PhenoHooks.partLost(entity, a.needsPart())) continue;
            if (a.mode() == AbilityPowerType.Mode.TOGGLE
                    && !view.isToggled(entity.getId(), power.id().toString())) continue;
            if (a.condition() != null) {
                if (ctx == null) ctx = new ConditionContext(entity);
                if (!a.condition().test(ctx)) continue;
            }
            return a;
        }
        return null;
    }
}
