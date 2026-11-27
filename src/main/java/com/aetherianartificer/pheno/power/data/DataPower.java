package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerDefinitions;
import com.aetherianartificer.pheno.power.PowerLayer;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One power loaded from data: a {@code data/<ns>/power/} file, a companion it declared inline, or a
 * power written inline in a grant. {@code json} is the normalized config the component was parsed
 * from, kept so clients can parse the same power. {@code expression} gates whether a bearer carries
 * it right now (its {@code condition}, for types that let the condition control presence).
 */
public record DataPower(ResourceLocation id, PowerComponent component, JsonObject json,
                        Component displayName, @Nullable Component description, @Nullable ResourceLocation icon,
                        String category, PowerLayer layer, boolean drawback, Condition expression,
                        @Nullable ResourceLocation parent, List<ResourceLocation> companions) {

    public PowerDefinitions.Definition definition() {
        return new PowerDefinitions.Definition(id, component, displayName, description, icon, parent != null, null);
    }
}
