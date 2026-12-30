package com.aetherianartificer.pheno;

import com.aetherianartificer.pheno.ability.AbilityToggles;
import com.aetherianartificer.pheno.ability.ActiveAbilities;
import com.aetherianartificer.pheno.ability.PowerTicker;
import com.aetherianartificer.pheno.ability.ResourceValues;
import com.aetherianartificer.pheno.apply.KeepInventory;
import com.aetherianartificer.pheno.apply.NaturalRegen;
import com.aetherianartificer.pheno.apply.StartingEquipment;
import com.aetherianartificer.pheno.collection.CollectionValues;
import com.aetherianartificer.pheno.damage.DamageHandler;
import com.aetherianartificer.pheno.harvest.InnateTool;
import com.aetherianartificer.pheno.harvest.ModifyHarvest;
import com.aetherianartificer.pheno.hook.PowerHooks;
import com.aetherianartificer.pheno.mobsignore.MobsIgnore;
import com.aetherianartificer.pheno.need.Needs;
import com.aetherianartificer.pheno.power.PowerTicks;
import com.aetherianartificer.pheno.power.types.PreventPowerType;
import com.aetherianartificer.pheno.prevent.Prevents;
import com.aetherianartificer.pheno.sound.PreventSounds;
import com.aetherianartificer.pheno.state.EntityStates;
import com.aetherianartificer.pheno.trigger.PowerTriggers;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Loader-neutral handlers for the game events Pheno's appliers hang off. {@link Pheno} maps each
 * NeoForge or Forge event onto one of these.
 */
public final class PhenoEvents {

    private PhenoEvents() {}

    public static void serverTick(MinecraftServer server) {
        com.aetherianartificer.pheno.action.ActionScheduler.tick(server);
        com.aetherianartificer.pheno.field.CloudManager.tick(server);
        com.aetherianartificer.pheno.capability.ModifierAuraSource.tick(server);
        com.aetherianartificer.pheno.seek.Seeks.tick(server);
    }

    public static void serverStopping(MinecraftServer server) {
        com.aetherianartificer.pheno.action.ActionScheduler.clear();
        com.aetherianartificer.pheno.combat.Dashes.clear();
        com.aetherianartificer.pheno.combat.Casts.clear();
        com.aetherianartificer.pheno.combat.Wards.clearAll();
        com.aetherianartificer.pheno.state.TimedFlags.clearAll();
        com.aetherianartificer.pheno.habit.Habits.clearAll();
        com.aetherianartificer.pheno.reservation.Reservations.clear(server);
        com.aetherianartificer.pheno.field.CloudManager.clear();
        com.aetherianartificer.pheno.power.data.DataPowerSync.clear();
        com.aetherianartificer.pheno.compat.temperature.PlayerWarmth.clear();
        Needs.clear();
    }

    public static void nightSkipped(net.minecraft.server.level.ServerLevel level, long dayTime) {
        double seconds = (dayTime - level.getDayTime()) / 20.0;
        List<LivingEntity> living = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof LivingEntity one) living.add(one);
        }
        // Entering a band can spawn or remove entities.
        for (LivingEntity one : living) Needs.pass(one, seconds);
    }

    public static void entityJoin(Entity entity) {
        if (entity.level() instanceof net.minecraft.server.level.ServerLevel) {
            com.aetherianartificer.pheno.combat.Minions.onJoin(entity);
        }
    }

    /** Every living entity's tick: carriers that are not players, unless their host ticks them itself. */
    public static void livingTick(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        com.aetherianartificer.pheno.power.data.DataPowerSync.tick(entity);
        Needs.tick(entity);
        if (entity instanceof Player || !(entity instanceof Mob mob)) return;
        if (!PhenoHooks.canCarry(mob) || PowerTicks.isHostTicked(mob)) return;
        PowerTicks.tickMob(mob);
    }

    public static void playerTick(ServerPlayer player) {
        PowerTicks.tickPlayer(player);
        ActiveAbilities.watchModes(player);
        com.aetherianartificer.pheno.compat.temperature.PlayerWarmth.tick(player);
    }

    public static void login(ServerPlayer player) {
        AbilityToggles.restore(player);
        AbilityToggles.syncTo(player);
        ActiveAbilities.syncView(player);
        StartingEquipment.grant(player);
        com.aetherianartificer.pheno.power.data.DataPowerSync.login(player);
    }

    /** After a data reload, or when one player joins: the data-power catalog. */
    public static void datapackSync(@Nullable ServerPlayer player, Iterable<ServerPlayer> everyone) {
        if (player == null) Needs.tagsChanged();
        if (player != null) com.aetherianartificer.pheno.power.data.DataPowerSync.login(player);
        else com.aetherianartificer.pheno.power.data.DataPowerSync.reloaded(everyone);
    }

    public static void logout(Player player) {
        ActiveAbilities.clear(player.getUUID());
        ResourceValues.clear(player.getUUID());
        AbilityToggles.clear(player.getUUID());
        com.aetherianartificer.pheno.power.data.DataPowerSync.forget(player.getUUID());
        com.aetherianartificer.pheno.compat.temperature.PlayerWarmth.forget(player.getUUID());
    }

    public static void clone(Player original, Player replacement, boolean wasDeath) {
        ResourceValues.onClone(original, replacement, wasDeath);
        EntityStates.onClone(original, replacement, wasDeath);
        Needs.onClone(original, replacement, wasDeath);
        AbilityToggles.onClone(replacement);
        if (wasDeath) KeepInventory.onClone(original, replacement);
    }

    public static void startTracking(ServerPlayer watcher, Entity target) {
        com.aetherianartificer.pheno.state.StateForms.syncTo(watcher, target);
        com.aetherianartificer.pheno.power.data.DataPowerSync.startTracking(watcher, target);
        Needs.startTracking(watcher, target);
        if (target instanceof LivingEntity living) {
            com.aetherianartificer.pheno.cosmetic.CosmeticWear.syncToWatcher(watcher, living);
            AbilityToggles.syncToWatcher(watcher, living);
        }
    }

    /** The damage after damage modifiers; 0 or less cancels it. Damage triggers get the modified amount, or the original when it is canceled. */
    public static float incomingDamage(LivingEntity victim, DamageSource source, float amount) {
        float modified = PhenoHooks.modifyDamage(victim, source, DamageHandler.modify(victim, source, amount));
        PowerTriggers.onDamage(victim, source, modified > 0f ? modified : amount);
        return modified;
    }

    /** Whether a power keeps the entity alive (the death event is canceled). */
    public static boolean preventDeath(LivingEntity entity, DamageSource source) {
        return PhenoHooks.survivesDeath(entity, source);
    }

    public static void death(LivingEntity entity, DamageSource source) {
        PowerTriggers.onDeath(entity, source);
        if (!(entity instanceof Player)) CollectionValues.onDeath(entity);
    }

    /** Whether a power stops this use; when it doesn't, the use has started. */
    public static boolean blocksItemUse(LivingEntity entity, ItemStack stack) {
        com.aetherianartificer.pheno.apply.Overfeed.onUseStart(entity);
        return Prevents.prevents(entity, PreventPowerType.What.ITEM_USE, stack);
    }

    public static boolean blocksSleep(Player player) {
        return Prevents.prevents(player, PreventPowerType.What.SLEEP);
    }

    public static boolean ignoresTarget(LivingEntity mob, @Nullable LivingEntity target) {
        return MobsIgnore.shouldIgnore(mob, target);
    }

    public static boolean blocksSound(Entity entity, @Nullable ResourceLocation sound) {
        return entity instanceof LivingEntity living && PreventSounds.shouldPrevent(living, sound);
    }

    public static void fall(LivingEntity entity) {
        PowerTriggers.onLand(entity);
    }

    public static void jump(LivingEntity entity) {
        PowerTriggers.onJump(entity);
        PowerHooks.jump(entity);
    }

    public static void changedDimension(LivingEntity entity, ResourceKey<Level> from) {
        PowerTriggers.onEnterDimension(entity, from);
    }

    public static void itemUseFinished(LivingEntity entity, ItemStack stack) {
        PowerTriggers.onItemUse(entity, stack);
        com.aetherianartificer.pheno.apply.Overfeed.onUseFinish(entity, stack);
    }

    public static void struckByLightning(Entity entity) {
        if (entity instanceof LivingEntity living) PowerTriggers.onStruckByLightning(living);
    }

    public static void equipmentChanged(LivingEntity entity) {
        PowerTriggers.onEquip(entity);
    }

    /** The knockback strength after modifiers; 0 or less cancels it. */
    public static float knockback(LivingEntity entity, float strength) {
        return PowerHooks.knockback(entity, strength);
    }

    public static void crafted(Player player, ItemStack result) {
        PowerTriggers.onCraft(player, result);
    }

    /** The heal amount after modifiers; 0 or less cancels it. Regen-disabling powers cancel it outright. */
    public static float heal(LivingEntity entity, float amount) {
        if (NaturalRegen.isSuppressed(entity)) return 0f;
        return PowerHooks.heal(entity, amount);
    }

    public static float breakSpeed(Player player, BlockState state, float speed) {
        return InnateTool.breakSpeed(player, state,
                PowerTicker.aerialBreakSpeed(player, PowerHooks.breakSpeed(player, speed)));
    }

    public static boolean allowsHarvest(Player player, BlockState state) {
        return ModifyHarvest.allows(player, state) || InnateTool.allowsHarvest(player, state);
    }

    public static int xp(Player player, int amount) {
        return PowerHooks.xpGain(player, amount);
    }
}
