package com.aetherianartificer.pheno.recipe;

import com.aetherianartificer.pheno.power.PowerDefinitions;
import com.aetherianartificer.pheno.power.types.RecipePowerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Gating for {@code recipe} genes. {@link #isGated} reports whether any gene restricts a
 * crafting output; {@link #canCraft} whether a given player is allowed it. The crafting
 * result-slot mixin uses both to block taking a gated result from a player who lacks the
 * granting gene.
 */
public final class GatedRecipes {

    private GatedRecipes() {}

    public static boolean isGated(Item result) {
        for (PowerDefinitions.Definition definition : PowerDefinitions.all()) {
            if (definition.component() instanceof RecipePowerType.Instance recipe && recipe.result() == result) return true;
        }
        return false;
    }

    public static boolean canCraft(Player player, Item result) {
        for (RecipePowerType.Instance recipe : com.aetherianartificer.pheno.power.Powers.componentsOf(player, RecipePowerType.Instance.class)) {
            if (recipe.result() == result) return true;
        }
        return false;
    }
}
