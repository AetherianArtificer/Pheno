package com.aetherianartificer.pheno.apply;

import com.aetherianartificer.pheno.power.types.StartingEquipmentPowerType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Grants a player the items from their expressed {@code starting_equipment} genes,
 * once per gene (tracked in the player's Pheno data). Run on login and when the origin
 * changes; a slotted item is equipped if that slot is free, else added to inventory.
 */
public final class StartingEquipment {

    private StartingEquipment() {}

    public static void grant(ServerPlayer player) {
        for (var gene : com.aetherianartificer.pheno.power.Powers.active(player)) {
            if (!(gene.component() instanceof StartingEquipmentPowerType.Instance instance)) continue;
            String geneId = gene.id().toString();
            if (granted(player, geneId)) continue;
            for (StartingEquipmentPowerType.Entry entry : instance.items()) {
                Item item = BuiltInRegistries.ITEM.getOptional(entry.item()).orElse(null);
                if (item == null) continue;
                ItemStack stack = new ItemStack(item, entry.count());
                if (entry.slot() != null && player.getItemBySlot(entry.slot()).isEmpty()) {
                    player.setItemSlot(entry.slot(), stack);
                } else if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
            markGranted(player, geneId);
        }
    }

    private static final String KEY = "pheno_starting_granted";

    private static boolean granted(ServerPlayer player, String id) {
        return com.aetherianartificer.pheno.marker.PlayerMarkers.root(player).getCompound(KEY).getBoolean(id);
    }

    private static void markGranted(ServerPlayer player, String id) {
        net.minecraft.nbt.CompoundTag root = com.aetherianartificer.pheno.marker.PlayerMarkers.root(player);
        net.minecraft.nbt.CompoundTag granted = root.getCompound(KEY);
        granted.putBoolean(id, true);
        root.put(KEY, granted);
        com.aetherianartificer.pheno.marker.PlayerMarkers.writeRoot(player, root);
    }
}
