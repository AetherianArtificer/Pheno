package com.aetherianartificer.pheno.compat.thirst;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.data.Mods;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.lang.reflect.Method;
import java.util.function.Supplier;

/** Survival Needs counts thirst to 100, so everything is divided by five here. */
public final class SurvivalNeedsThirstBridge implements ThirstCompatBridge {
    public static final SurvivalNeedsThirstBridge INSTANCE = new SurvivalNeedsThirstBridge();

    private static final double SCALE = 5;
    private static final double CLEAN_WATER = 35, DIRTY_WATER = 5, HYDRATION_POTION = 25, MILK = 45, STEW = 18, HONEY = 10;
    private static final int DIRTY_PURITY = 1;
    private static final int SICK_TICKS = 60;

    private SurvivalNeedsThirstBridge() {}

    private static final class Api {
        private static final String ROOT = "com.javic.minecraftneeds.common.";
        private static final Api FOUND = find();

        private final Supplier<?> enabled;
        private final Method waterType, hydrationPotion, get, add, sync, thirstGain;
        private final Class<?> drink;
        private final Object thirst;

        private Api() throws ReflectiveOperationException {
            enabled = (Supplier<?>) Class.forName(ROOT + "config.NeedsConfig").getField("ENABLE_NEEDS").get(null);
            waterType = Class.forName(ROOT + "water.NeedsWaterHelper").getMethod("getWaterBottleType", ItemStack.class);
            hydrationPotion = Class.forName(ROOT + "potion.NeedsPotionHelper").getMethod("isHydrationPotion", ItemStack.class);
            drink = Class.forName(ROOT + "item.NeedsDrinkItem");
            thirstGain = drink.getMethod("thirstGain");
            Class<?> type = Class.forName(ROOT + "needs.NeedType");
            thirst = type.getField("THIRST").get(null);
            Class<?> helper = Class.forName(ROOT + "needs.NeedsHelper");
            get = helper.getMethod("getNeed", ServerPlayer.class, type);
            add = helper.getMethod("addNeed", ServerPlayer.class, type, double.class);
            sync = Class.forName(ROOT + "network.NeedsNetworking").getMethod("syncToPlayer", ServerPlayer.class);
        }

        private static Api find() {
            try {
                return new Api();
            } catch (ReflectiveOperationException | LinkageError exception) {
                Pheno.LOGGER.warn("Unable to read Survival Needs", exception);
                return null;
            }
        }
    }

    private static Object call(Method method, Object on, Object... with) {
        try {
            return method.invoke(on, with);
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    @Override public boolean isActive() { return Mods.isLoaded("minecraftneeds") && Api.FOUND != null; }

    @Override
    public boolean isThirstEnabled() {
        try {
            return Boolean.TRUE.equals(Api.FOUND.enabled.get());
        } catch (IllegalStateException exception) {
            // The config may not have loaded yet.
            return false;
        }
    }

    private static String water(ItemStack stack) {
        return stack.is(Items.POTION) && call(Api.FOUND.waterType, null, stack) instanceof Enum<?> type ? type.name() : "";
    }

    private static double gain(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (Api.FOUND.drink.isInstance(stack.getItem())) {
            return call(Api.FOUND.thirstGain, stack.getItem()) instanceof Number gain ? gain.doubleValue() : 0;
        }
        if (stack.is(Items.POTION)) {
            if (Boolean.TRUE.equals(call(Api.FOUND.hydrationPotion, null, stack))) return HYDRATION_POTION;
            return switch (water(stack)) {
                case "CLEAN" -> CLEAN_WATER;
                case "DIRTY" -> DIRTY_WATER;
                default -> 0;
            };
        }
        if (stack.is(Items.MILK_BUCKET)) return MILK;
        if (stack.is(Items.HONEY_BOTTLE)) return HONEY;
        return stack.is(Items.MUSHROOM_STEW) || stack.is(Items.BEETROOT_SOUP) || stack.is(Items.RABBIT_STEW)
                || stack.is(Items.SUSPICIOUS_STEW) ? STEW : 0;
    }

    @Override public boolean itemRestoresThirst(ItemStack stack) { return hydration(stack) > 0; }

    @Override
    public boolean isDrink(ItemStack stack) {
        return Api.FOUND.drink.isInstance(stack.getItem()) || stack.is(Items.POTION) && itemRestoresThirst(stack)
                || stack.is(Items.MILK_BUCKET) || stack.is(Items.HONEY_BOTTLE);
    }

    @Override public boolean isPurityWaterContainer(ItemStack stack) { return !water(stack).isEmpty(); }
    @Override public int hydration(ItemStack stack) { return (int) Math.round(gain(stack) / SCALE); }
    @Override public int quenched(ItemStack stack) { return 0; }

    @Override
    public int purity(ItemStack stack) {
        return switch (water(stack)) {
            case "DIRTY" -> DIRTY_PURITY;
            case "SALT" -> 0;
            default -> PURITY_PURIFIED;
        };
    }

    @Override public float exhaustionBiomeModifier(Level level, BlockPos pos) { return level.dimension() == Level.NETHER ? 1.5f : 1; }
    @Override public boolean extraHydrationToQuenched() { return false; }

    @Override
    public PurityResult evaluatePurity(int purity, RandomSource random) {
        return new PurityResult(purity > 0, purity < PURITY_PURIFIED, purity == DIRTY_PURITY, purity);
    }

    @Override
    public boolean applyWaterSickness(LivingEntity drinker, ItemStack stack, RandomSource random) {
        int purity = purity(stack);
        if (purity < PURITY_PURIFIED) drinker.addEffect(new MobEffectInstance(MobEffects.CONFUSION, SICK_TICKS));
        if (purity == DIRTY_PURITY) drinker.addEffect(new MobEffectInstance(MobEffects.POISON, SICK_TICKS));
        return true;
    }

    @Override public ResourceLocation iconTexture() { return ResourceLocation.tryParse("minecraftneeds:textures/gui/needs/normal/white/thirst.png"); }
    @Override public ThirstIconInfo iconInfo(int thirst) { return new ThirstIconInfo(iconTexture(), 0, 0, 9, 9); }

    /** Its furnaces only take dirty bottles. */
    @Override public boolean supportsPurification() { return true; }
    @Override public boolean canBoil(ItemStack stack) { return water(stack).equals("DIRTY"); }

    @Override
    public double playerThirst(Player player) {
        return player instanceof ServerPlayer server && call(Api.FOUND.get, null, server, Api.FOUND.thirst) instanceof Number thirst
                ? thirst.doubleValue() / SCALE : Double.NaN;
    }

    @Override
    public boolean restorePlayerThirst(Player player, int immediate, int lasting) {
        if (!(player instanceof ServerPlayer server) || immediate <= 0) return false;
        if (call(Api.FOUND.add, null, server, Api.FOUND.thirst, immediate * SCALE) == null) return false;
        call(Api.FOUND.sync, null, server);
        return true;
    }
}
