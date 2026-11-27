package com.aetherianartificer.pheno.lifestage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * The life stage an entity presents as, and the open tags of that stage. A host with its own life
 * cycle answers first. Without one, MCA's age states apply to MCA villagers (when MCA is installed),
 * then vanilla's baby flag; everyone else is an adult. Stage tags come only from a host.
 */
public final class LifeStages {

    /** A host's life cycle. Null from either method leaves that entity to the next reader. */
    public interface Host {
        @Nullable LifeStage stage(LivingEntity entity);

        /** The tags of the entity's current stage, or null when the host does not track it. */
        default @Nullable Set<ResourceLocation> tags(LivingEntity entity) {
            return null;
        }
    }

    private static volatile @Nullable Host host;
    private static final CopyOnWriteArrayList<Function<LivingEntity, LifeStage>> READERS = new CopyOnWriteArrayList<>();

    private LifeStages() {}

    public static void setHost(@Nullable Host model) {
        host = model;
    }

    /** Adds a stage reader that runs before the vanilla baby flag (an integration's own ages). */
    public static void registerReader(Function<LivingEntity, LifeStage> reader) {
        READERS.add(reader);
    }

    public static LifeStage of(LivingEntity entity) {
        Host h = host;
        if (h != null) {
            LifeStage stage = h.stage(entity);
            if (stage != null) return stage;
        }
        for (Function<LivingEntity, LifeStage> reader : READERS) {
            LifeStage stage = reader.apply(entity);
            if (stage != null) return stage;
        }
        return entity.isBaby() ? LifeStage.BABY : LifeStage.ADULT;
    }

    /** The current stage's tags; empty without a host, so a tag test fails closed. */
    public static Set<ResourceLocation> tags(LivingEntity entity) {
        Host h = host;
        if (h != null) {
            Set<ResourceLocation> tags = h.tags(entity);
            if (tags != null) return tags;
        }
        return Set.of();
    }
}
