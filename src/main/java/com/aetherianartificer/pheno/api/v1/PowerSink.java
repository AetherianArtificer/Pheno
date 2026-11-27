package com.aetherianartificer.pheno.api.v1;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/** Where a {@link PowerSource} hands over the powers it gives. */
public interface PowerSink {

    /**
     * Gives the power {@code id}, defined as in a power file ({@code "type"} and its fields). Pheno parses a definition
     * once and reuses it while the same JSON comes back under that id. An invalid definition is logged once and skipped.
     */
    void add(ResourceLocation id, JsonObject definition);

    /** Gives the power {@code id}, already parsed with {@link Powers#parse}. Anything else is skipped. */
    void add(ResourceLocation id, Object parsed);
}
