package com.aetherianartificer.pheno.resource;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Where an entity's named resource meters live (mana, a triple-jump counter, a state's owned
 * amount). Pheno's own {@code pheno:resource} power registers a store; a host mod can register
 * another. The first store that has the resource answers.
 */
public final class ResourceStores {

    /** One source of resource meters. */
    public interface ResourceStore {
        /** Whether this entity carries the resource through this store. */
        boolean available(LivingEntity entity, ResourceLocation resource);

        int get(LivingEntity entity, ResourceLocation resource);

        void set(LivingEntity entity, ResourceLocation resource, int value);

        default void change(LivingEntity entity, ResourceLocation resource, int delta) {
            set(entity, resource, get(entity, resource) + delta);
        }
    }

    private static final List<ResourceStore> STORES = new CopyOnWriteArrayList<>();

    private ResourceStores() {}

    public static void register(ResourceStore store) {
        if (store != null) STORES.add(store);
    }

    private static ResourceStore storeFor(LivingEntity entity, ResourceLocation resource) {
        if (entity == null || resource == null) return null;
        for (ResourceStore store : STORES) {
            if (store.available(entity, resource)) return store;
        }
        return null;
    }

    public static boolean available(LivingEntity entity, ResourceLocation resource) {
        return storeFor(entity, resource) != null;
    }

    public static int get(LivingEntity entity, ResourceLocation resource) {
        ResourceStore store = storeFor(entity, resource);
        return store == null ? 0 : store.get(entity, resource);
    }

    public static void set(LivingEntity entity, ResourceLocation resource, int value) {
        ResourceStore store = storeFor(entity, resource);
        if (store != null) store.set(entity, resource, value);
    }

    public static void change(LivingEntity entity, ResourceLocation resource, int delta) {
        ResourceStore store = storeFor(entity, resource);
        if (store != null) store.change(entity, resource, delta);
    }
}
