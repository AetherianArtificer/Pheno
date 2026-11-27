package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Entity movement, pose, flight, and collision checks. */
public final class MovementConditionType implements ConditionType {

    public static final String KEY = "pheno:movement";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    @Nullable
    public Condition parse(JsonObject json) {
        String movement = GsonHelper.getAsString(json, "movement", "").toLowerCase(Locale.ROOT);
        return switch (movement) {
            case "grounded", "on_ground" -> ctx -> ctx.entity().onGround();
            case "moving" -> ctx -> ctx.entity().getDeltaMovement().horizontalDistanceSqr() > 1.0e-6;
            case "sneaking" -> ctx -> ctx.entity().isShiftKeyDown();
            case "sprinting" -> ctx -> ctx.entity().isSprinting();
            case "crawling" -> ctx -> ctx.entity().isVisuallyCrawling();
            case "swimming" -> ctx -> ctx.entity().isSwimming();
            case "climbing" -> ctx -> ctx.entity().onClimbable();
            case "sleeping" -> ctx -> ctx.entity().isSleeping();
            case "fall_flying" -> ctx -> ctx.entity().isFallFlying();
            case "parachuting" -> ctx -> com.aetherianartificer.pheno.locomotion.ParachutePhysics.isOpen(ctx.entity());
            case "ascending" -> ctx -> ctx.entity().getDeltaMovement().y > 0.08;
            case "descending" -> ctx -> !ctx.entity().onGround() && ctx.entity().getDeltaMovement().y < -0.08;
            case "creative_flying" -> ctx -> ctx.entity() instanceof Player player && player.getAbilities().flying;
            case "colliding_horizontally" -> ctx -> ctx.entity().horizontalCollision;
            case "colliding_vertically" -> ctx -> ctx.entity().verticalCollision;
            case "emoting" -> ctx -> com.aetherianartificer.pheno.PhenoHooks.flag("emoting", ctx.entity());
            case "reacting" -> ctx -> com.aetherianartificer.pheno.PhenoHooks.flag("reacting", ctx.entity());
            default -> null;
        };
    }
}
