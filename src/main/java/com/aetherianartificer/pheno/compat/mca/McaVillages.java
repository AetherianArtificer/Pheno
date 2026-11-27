package com.aetherianartificer.pheno.compat.mca;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.server.world.data.Building;
import net.conczin.mca.server.world.data.Village;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** MCA village lookups shared by the MCA conditions. */
public final class McaVillages {

    /** MCA's floor-system v2 keeps grouped sites in a separate external map; null before the split. */
    private static final @Nullable Method GET_EXTERNAL_MAP;

    static {
        Method externalMap = null;
        try {
            externalMap = Village.class.getMethod("getExternalBuildingMap");
        } catch (ReflectiveOperationException ignored) {
            // Pre-v2 MCA: one buildings map.
        }
        GET_EXTERNAL_MAP = externalMap;
    }

    private McaVillages() {}

    /** Every building of the village by id: functional rooms plus, on v2, external grouped sites. Read-only. */
    @SuppressWarnings("unchecked")
    public static Map<Integer, Building> allById(Village village) {
        Map<Integer, Building> rooms = village.getBuildings();
        Map<Integer, Building> external = null;
        if (GET_EXTERNAL_MAP != null) {
            try {
                external = (Map<Integer, Building>) GET_EXTERNAL_MAP.invoke(village);
            } catch (ReflectiveOperationException ignored) {
                external = null;
            }
        }
        if (external == null || external.isEmpty()) return rooms;
        Map<Integer, Building> out = new LinkedHashMap<>(rooms);
        out.putAll(external);
        return out;
    }

    /** The village an entity stands in: a villager's home village when inside it, else the nearest one whose border holds them. */
    public static Optional<Village> villageOf(LivingEntity entity) {
        if (entity instanceof VillagerEntityMCA villager) {
            Optional<Village> home = villager.getResidency().getHomeVillage();
            if (home.isPresent() && home.get().isWithinBorder(villager)) return home;
        }
        return Village.findNearest(entity).filter(village -> village.isWithinBorder(entity));
    }

    /** Both entities stand inside the borders of the same village. Strangers fail it. */
    public static boolean shareAVillage(LivingEntity actor, LivingEntity target) {
        Optional<Village> mine = villageOf(actor);
        if (mine.isEmpty()) return false;
        Optional<Village> theirs = villageOf(target);
        return theirs.isPresent() && mine.get().getId() == theirs.get().getId();
    }
}
