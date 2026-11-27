package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;

/**
 * A race whose players keep their inventory and XP on death. Enforced by canceling
 * the inventory drop and copying it onto the respawned player.
 *
 * <p>JSON: {@code { "type":"pheno:keep_inventory" }}. An optional {@code condition} is read at the
 * moment of death.</p>
 */
public final class KeepInventoryPowerType implements PowerType {

    @Override
    public com.aetherianartificer.pheno.power.PowerLayer layer() {
        return com.aetherianartificer.pheno.power.PowerLayer.BEING;
    }

    public static final String KEY = "pheno:keep_inventory";

    /** {@code condition} is read when the bearer dies; null keeps the inventory always. */
    public record Instance(@org.jetbrains.annotations.Nullable com.aetherianartificer.pheno.condition.Condition condition)
            implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        com.aetherianartificer.pheno.condition.Condition condition = json.has("condition")
                ? com.aetherianartificer.pheno.condition.Conditions.parse(json.get("condition")) : null;
        if (json.has("condition") && condition == null) return null;
        return new Instance(condition);
    }
}
