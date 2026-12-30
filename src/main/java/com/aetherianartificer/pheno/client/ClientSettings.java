package com.aetherianartificer.pheno.client;

import net.minecraft.client.Minecraft;

import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/** Client accessibility settings Pheno's cues respect. A host with its own reduce-motion setting supplies it. */
public final class ClientSettings {

    private static volatile BooleanSupplier reduceMotion = () -> false;

    private static volatile @Nullable DoubleSupplier intensity;

    private ClientSettings() {}

    /** A host's own effect intensity (0 = off, 1 = full) in place of the default. Null restores it. */
    public static void setEffectIntensity(@Nullable DoubleSupplier supplier) {
        intensity = supplier;
    }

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

    /** Effect intensity multiplier (0 = off, 1 = full): a host's, or Minecraft's Screen Effect Scale and reduce motion. */
    public static float effectIntensity() {
        DoubleSupplier host = intensity;
        if (host != null) return (float) Math.max(0, Math.min(1, host.getAsDouble()));
        if (isReduceMotion()) return 0f;
        return (float) Minecraft.getInstance().options.screenEffectScale().get().doubleValue();
    }

    public static boolean highContrast() {
        return Minecraft.getInstance().options.highContrast().get();
    }
}
