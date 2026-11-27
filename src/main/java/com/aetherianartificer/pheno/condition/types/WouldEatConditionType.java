package com.aetherianartificer.pheno.condition.types;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonObject;

/**
 * True when the entity would eat the item in question (a gift being offered). By default that is any
 * food; a host with diets decides instead (what the diet accepts and what does no harm). False with no item.
 *
 * <p>JSON: {@code { "type":"pheno:would_eat" }}</p>
 */
public final class WouldEatConditionType implements ConditionType {
    public static final String KEY = "pheno:would_eat";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        return ctx -> ctx.entity() != null && !ctx.item().isEmpty()
                && eats.test(ctx.item(), ctx.entity());
    }

    private static boolean isFood(net.minecraft.world.item.ItemStack stack) {
        //? if >=1.21 {
        return stack.has(net.minecraft.core.component.DataComponents.FOOD);
        //?} else {
        /*return stack.getItem().isEdible();
        *///?}
    }

    private static volatile java.util.function.BiPredicate<net.minecraft.world.item.ItemStack, net.minecraft.world.entity.LivingEntity> eats =
            (stack, entity) -> isFood(stack);

    /** Replaces the food test with a host's diet rules. */
    public static void setDiet(java.util.function.BiPredicate<net.minecraft.world.item.ItemStack, net.minecraft.world.entity.LivingEntity> test) {
        eats = test == null ? (stack, entity) -> isFood(stack) : test;
    }
}
