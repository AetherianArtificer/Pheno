package com.aetherianartificer.pheno.habit;

import com.aetherianartificer.pheno.action.block.BlockAction;
import com.aetherianartificer.pheno.action.block.BlockActionContext;
import com.aetherianartificer.pheno.action.block.BlockActionType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * Counts a go at a habit when the actions before it succeeded:
 * {@code { "type": "pheno:habit_done", "habit": "cleaning" }}. {@code "round": true} finishes the whole round.
 */
public final class HabitDoneBlockActionType implements BlockActionType {
    public static final String KEY = "pheno:habit_done";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public BlockAction parse(JsonObject json) {
        String habit = GsonHelper.getAsString(json, "habit", "");
        if (!Habits.validName(habit)) return null;
        boolean round = GsonHelper.getAsBoolean(json, "round", false);
        return new BlockAction() {
            @Override
            public boolean canRun(BlockActionContext context) {
                return true;
            }

            @Override
            public void run(BlockActionContext context) {
                if (context.succeeded() && context.cause() != null) Habits.did(context.cause(), habit, round);
            }
        };
    }
}
