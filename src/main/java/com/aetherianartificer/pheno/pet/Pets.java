package com.aetherianartificer.pheno.pet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Giving a keeper a new pet, and setting where a keeper's pets rest. A host with its own pets (a
 * villager's dog) answers first. Without one, a player adopts the vanilla way: a tameable animal or
 * a horse is tamed to them. Rest spots need a host.
 */
public final class Pets {

    /**
     * Where pets rest: the nearest building of one of {@code buildings}, else the keeper's home when
     * {@code home}, else the building the keeper stands in. {@code inside} picks a spot in it, else
     * just outside. {@code petType} limits it to one kind of pet.
     */
    public record RestSpot(List<String> buildings, boolean home, boolean inside, @Nullable ResourceLocation petType) {}

    public interface Host {
        /** The new pet, or null when this host does not keep pets for {@code keeper}. */
        default @Nullable Entity adopt(ServerLevel level, EntityType<?> type, LivingEntity keeper, boolean essential) {
            return null;
        }

        /** Whether the host set a rest spot for any of the keeper's pets. */
        default boolean rest(LivingEntity keeper, RestSpot spot) {
            return false;
        }
    }

    private static volatile @Nullable Host host;

    private Pets() {}

    public static void setHost(@Nullable Host model) {
        host = model;
    }

    public static @Nullable Entity adopt(ServerLevel level, EntityType<?> type, LivingEntity keeper, boolean essential) {
        Host h = host;
        if (h != null) {
            Entity pet = h.adopt(level, type, keeper, essential);
            if (pet != null) return pet;
        }
        return keeper instanceof Player player ? tame(level, type, player) : null;
    }

    public static boolean rest(LivingEntity keeper, RestSpot spot) {
        Host h = host;
        return h != null && h.rest(keeper, spot);
    }

    /** A tameable animal or a horse, tamed to the player beside them; null for anything that cannot be tamed. */
    private static @Nullable Entity tame(ServerLevel level, EntityType<?> type, Player player) {
        Entity created = type.create(level);
        if (created == null) return null;
        if (created instanceof TamableAnimal animal) {
            animal.tame(player);
        } else if (created instanceof AbstractHorse horse) {
            horse.tameWithName(player);
        } else {
            created.discard();
            return null;
        }
        created.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0f);
        if (created instanceof net.minecraft.world.entity.Mob mob) {
            //? if >=1.21 {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            //?} else {
            /*mob.finalizeSpawn(level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            *///?}
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(created);
        return created;
    }
}
