package com.aetherianartificer.pheno.power;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Every power definition the host mods know by id, whether or not anyone carries it now: a
 * genetics host's genes, a professions host's skills, a malady's stage powers. Names, icons and
 * companion links come from here. Catalogs register in priority order; the first that knows an id
 * answers.
 */
public final class PowerDefinitions {

    /**
     * One known power. {@code companion} marks a power derived from another (an inline resource
     * meter, a counter-cast) that is never offered on its own. {@code source} is the heading a
     * picker groups it under, or null for the default.
     */
    public record Definition(ResourceLocation id, PowerComponent component,
                             @Nullable Component displayName, @Nullable Component description,
                             @Nullable ResourceLocation icon, boolean companion, @Nullable String source) {
        public Definition(ResourceLocation id, PowerComponent component) {
            this(id, component, null, null, null, false, null);
        }
    }

    /** One host mod's definitions. */
    public interface Catalog {
        @Nullable Definition byId(ResourceLocation id);

        Iterable<Definition> all();

        /** The power that declared {@code id} as one of its companions, or null. */
        default @Nullable ResourceLocation parentOf(ResourceLocation id) {
            return null;
        }
    }

    private static final List<Catalog> CATALOGS = new CopyOnWriteArrayList<>();

    private PowerDefinitions() {}

    public static void register(Catalog catalog) {
        if (catalog != null) CATALOGS.add(catalog);
    }

    public static @Nullable Definition byId(@Nullable ResourceLocation id) {
        if (id == null) return null;
        for (Catalog catalog : CATALOGS) {
            Definition definition = catalog.byId(id);
            if (definition != null) return definition;
        }
        return null;
    }

    public static @Nullable PowerComponent component(@Nullable ResourceLocation id) {
        Definition definition = byId(id);
        return definition == null ? null : definition.component();
    }

    public static boolean isCompanion(@Nullable ResourceLocation id) {
        Definition definition = byId(id);
        return definition != null && definition.companion();
    }

    /** The power that declared {@code id} as one of its companions (a counter-cast inside an ability), or null. */
    public static @Nullable ResourceLocation parentOf(@Nullable ResourceLocation id) {
        if (id == null) return null;
        for (Catalog catalog : CATALOGS) {
            ResourceLocation parent = catalog.parentOf(id);
            if (parent != null) return parent;
        }
        return null;
    }

    public static List<Definition> all() {
        List<Definition> out = new ArrayList<>();
        for (Catalog catalog : CATALOGS) {
            for (Definition definition : catalog.all()) out.add(definition);
        }
        return out;
    }
}
