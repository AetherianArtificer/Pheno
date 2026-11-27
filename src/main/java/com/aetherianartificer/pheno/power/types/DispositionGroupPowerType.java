package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/**
 * Puts the carrier in a disposition group, ahead of its {@code entity_group} gene and body type,
 * so an aspect can change who counts it as kin or enemy.
 *
 * <p>JSON: {@code { "type":"pheno:disposition_group", "group":"vampire" }}</p>
 */
public final class DispositionGroupPowerType implements PowerType {

    @Override
    public com.aetherianartificer.pheno.power.PowerLayer layer() {
        return com.aetherianartificer.pheno.power.PowerLayer.HABITS;
    }

    public static final String KEY = "pheno:disposition_group";
    private static final ResourceLocation LOCUS = ResourceLocation.tryParse(KEY);

    public record Instance(String group) implements PowerComponent {
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        String group = GsonHelper.getAsString(json, "group", "").trim();
        return group.isEmpty() ? null : new Instance(group);
    }

    @Override
    public ResourceLocation defaultLocus(PowerComponent instance) {
        return LOCUS;
    }
}
