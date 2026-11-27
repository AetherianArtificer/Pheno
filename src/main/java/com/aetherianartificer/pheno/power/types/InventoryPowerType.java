package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * A personal storage container the bearer opens with an Root Ability key (Roots'
 * {@code inventory}, e.g. the Shulker's pocket). {@code size} is rounded to a chest row
 * (9-54 slots); {@code slot} (1-8) claims a key (0 auto-assigns); {@code drop_on_death}
 * controls whether the contents survive death (default keep). Player-only at runtime
 * (villagers don't open menus); the contents persist in the player's saved data.
 *
 * <p>JSON: {@code { "type":"pheno:inventory", "size":27, "slot":1 }}</p>
 */
public final class InventoryPowerType implements PowerType {

    @Override
    public com.aetherianartificer.pheno.power.PowerLayer layer() {
        return com.aetherianartificer.pheno.power.PowerLayer.BEING;
    }

    public static final String KEY = "pheno:inventory";

    public record Instance(int size, int slot, boolean dropOnDeath) implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        int rows = Math.max(1, Math.min(6, (GsonHelper.getAsInt(json, "size", 27) + 8) / 9));
        int slot = GsonHelper.getAsInt(json, "slot", 0);
        boolean dropOnDeath = GsonHelper.getAsBoolean(json, "drop_on_death", false);
        return new Instance(rows * 9, slot, dropOnDeath);
    }
}
