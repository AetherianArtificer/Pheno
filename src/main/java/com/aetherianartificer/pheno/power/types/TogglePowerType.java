package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * A standalone on/off toggle bound to an Root Ability key (Apoli's {@code toggle}). It
 * does nothing itself; other genes gate on it with a {@code toggled} condition (Apoli's
 * {@code power_active}). State lives in {@code AbilityToggles}, flipped by the key the same
 * way a toggle-mode ability is. {@code slot} (1-8) claims a key; 0 auto-assigns.
 *
 * <p>{@code ai_trigger} (default {@code never}) lets villagers manage the toggle
 * themselves: the AI holds it ON while the trigger condition is true and releases it
 * when it stops, like a mender switching on when a neighbour is hurt.</p>
 *
 * <p>JSON: {@code { "type":"pheno:toggle", "slot":1, "ai_trigger":"when_hurt_nearby" }}</p>
 */
public final class TogglePowerType implements PowerType {

    public static final String KEY = "pheno:toggle";

    public record Instance(int slot, ActiveAbilityPowerType.AiTrigger aiTrigger) implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        return new Instance(GsonHelper.getAsInt(json, "slot", 0),
                ActiveAbilityPowerType.AiTrigger.byKey(GsonHelper.getAsString(json, "ai_trigger", "never")));
    }
}
