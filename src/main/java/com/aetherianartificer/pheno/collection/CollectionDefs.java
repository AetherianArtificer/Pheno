package com.aetherianartificer.pheno.collection;

import com.aetherianartificer.pheno.power.types.CollectionPowerType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Collection stores declared outside a gene, in {@code data/<ns>/collection/}.
 *
 * <p>A collection is a store of accumulated per-holder state; being genetic is a
 * separate question. Declaring one as a gene forced every non-genetic system —
 * a social tie, a faction roll, a grudge — to invent a gene nobody inherits, so
 * the same config is declarable on its own. {@link CollectionValues} resolves a
 * gene first and falls back here, which leaves existing gene-declared
 * collections untouched.</p>
 */
public final class CollectionDefs {

    private static volatile Map<ResourceLocation, CollectionPowerType.Instance> ENTRIES = Map.of();

    private CollectionDefs() {}

    public static void replaceAll(Map<ResourceLocation, CollectionPowerType.Instance> entries) {
        ENTRIES = Map.copyOf(entries);
    }

    public static @Nullable CollectionPowerType.Instance byId(ResourceLocation id) {
        return ENTRIES.get(id);
    }

    public static Map<ResourceLocation, CollectionPowerType.Instance> all() {
        return ENTRIES;
    }
}
