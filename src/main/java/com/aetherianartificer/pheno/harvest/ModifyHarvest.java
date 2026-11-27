package com.aetherianartificer.pheno.harvest;

import com.aetherianartificer.pheno.power.types.ModifyHarvestPowerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Server-side check for {@code modify_harvest} genes: may the player harvest this block
 * by gene grant? Called from the harvest-check event.
 */
public final class ModifyHarvest {

    private ModifyHarvest() {}

    public static boolean allows(Player player, BlockState state) {
        if (player == null) return false;
        List<ModifyHarvestPowerType.Instance> genes =
                com.aetherianartificer.pheno.power.Powers.componentsOf(player, ModifyHarvestPowerType.Instance.class);
        for (ModifyHarvestPowerType.Instance gene : genes) {
            if (gene.allow() && gene.matches(state)) return true;
        }
        return false;
    }
}
