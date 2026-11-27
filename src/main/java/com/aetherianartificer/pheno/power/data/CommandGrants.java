package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.marker.PlayerMarkers;
import com.aetherianartificer.pheno.power.Powers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Powers {@code /pheno grant} gave one entity, by id. Kept on the entity: in a player's Pheno data
 * (it survives death), or in a mob's persistent data.
 */
public final class CommandGrants {

    private static final String KEY = "pheno:granted";

    private CommandGrants() {}

    public static boolean has(LivingEntity entity) {
        return !list(entity).isEmpty();
    }

    public static List<ResourceLocation> granted(LivingEntity entity) {
        ListTag list = list(entity);
        if (list.isEmpty()) return List.of();
        List<ResourceLocation> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            if (id != null) out.add(id);
        }
        return out;
    }

    /** Adds a power; false when the entity already had it. */
    public static boolean grant(LivingEntity entity, ResourceLocation power) {
        List<ResourceLocation> current = new ArrayList<>(granted(entity));
        if (current.contains(power)) return false;
        current.add(power);
        write(entity, current);
        return true;
    }

    /** Removes a power; false when the entity did not have it. */
    public static boolean revoke(LivingEntity entity, ResourceLocation power) {
        List<ResourceLocation> current = new ArrayList<>(granted(entity));
        if (!current.remove(power)) return false;
        write(entity, current);
        return true;
    }

    private static ListTag list(LivingEntity entity) {
        CompoundTag root = entity instanceof Player player ? PlayerMarkers.root(player) : entity.getPersistentData();
        return root.getList(KEY, Tag.TAG_STRING);
    }

    private static void write(LivingEntity entity, List<ResourceLocation> ids) {
        ListTag list = new ListTag();
        for (ResourceLocation id : ids) list.add(StringTag.valueOf(id.toString()));
        if (entity instanceof Player player) {
            CompoundTag root = PlayerMarkers.root(player);
            if (list.isEmpty()) root.remove(KEY); else root.put(KEY, list);
            PlayerMarkers.writeRoot(player, root);
        } else if (list.isEmpty()) {
            entity.getPersistentData().remove(KEY);
        } else {
            entity.getPersistentData().put(KEY, list);
        }
        Powers.invalidate(entity);
    }
}
