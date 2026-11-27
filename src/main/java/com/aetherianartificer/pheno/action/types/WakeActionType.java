package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.google.gson.JsonObject;

/**
 * {@code pheno:wake}: wakes the entity if it is asleep.
 *
 * <p>JSON: {@code { "type":"pheno:wake" }}</p>
 */
public final class WakeActionType implements ActionType {
    public static final String KEY = "pheno:wake";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        return ctx -> {
            var entity = ctx.entity();
            if (entity == null || !entity.isSleeping()) return;
            if (entity instanceof net.minecraft.world.entity.player.Player player) player.stopSleepInBed(true, true);
            else entity.stopSleeping();
        };
    }
}
