package com.aetherianartificer.pheno.power;

import com.aetherianartificer.pheno.ability.ActiveAbilities;
import com.aetherianartificer.pheno.ability.PowerTicker;
import com.aetherianartificer.pheno.ability.ResourceValues;
import com.aetherianartificer.pheno.attribute.AttributeApplier;
import com.aetherianartificer.pheno.collection.CollectionValues;
import com.aetherianartificer.pheno.fx.RootOverlays;
import com.aetherianartificer.pheno.locomotion.Locomotion;
import com.aetherianartificer.pheno.locomotion.fly.DriftPilot;
import com.aetherianartificer.pheno.state.EntityStates;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.function.Predicate;

/**
 * The per-entity power tick, in the order the appliers expect. Pheno drives players and every other
 * carrier itself; a host that runs its own per-entity tick (to interleave its AI) claims those
 * entities with {@link #setHostTicked} and calls {@link #tickMob} from that tick.
 */
public final class PowerTicks {

    private static volatile Predicate<LivingEntity> hostTicked = e -> false;

    private PowerTicks() {}

    /** Entities whose power tick the host calls itself; Pheno skips them. */
    public static void setHostTicked(Predicate<LivingEntity> test) {
        hostTicked = test == null ? e -> false : test;
    }

    public static boolean isHostTicked(LivingEntity entity) {
        return hostTicked.test(entity);
    }

    public static void tickPlayer(ServerPlayer player) {
        PowerTicker.tick(player);
        AttributeApplier.tick(player);
        ResourceValues.tick(player);
        CollectionValues.tick(player);
        EntityStates.tick(player);
        ResourceValues.syncTo(player);
        RootOverlays.syncTo(player);
    }

    public static void tickMob(Mob mob) {
        PowerTicker.tick(mob);
        AttributeApplier.tick(mob);
        ActiveAbilities.aiTick(mob);
        DriftPilot.maintain(mob);
        Locomotion.tick(mob);
        ResourceValues.tick(mob);
        CollectionValues.tick(mob);
        EntityStates.tick(mob);
    }
}
