package com.aetherianartificer.pheno.client;

import net.minecraft.client.Minecraft;

import java.util.function.BooleanSupplier;

/** Client accessibility settings Pheno's cues respect. A host with its own reduce-motion setting supplies it. */
public final class ClientSettings {

    private static volatile BooleanSupplier reduceMotion = () -> false;

    private ClientSettings() {}

    public static void setReduceMotion(BooleanSupplier supplier) {
        reduceMotion = supplier == null ? () -> false : supplier;
    }

    public static boolean isReduceMotion() {
        try {
            return reduceMotion.getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Effect intensity multiplier (0 = off, 1 = full), from Minecraft's Screen Effect Scale and reduce motion. */
    public static float effectIntensity() {
        if (isReduceMotion()) return 0f;
        return (float) Minecraft.getInstance().options.screenEffectScale().get().doubleValue();
    }
}
