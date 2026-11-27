package com.aetherianartificer.pheno.compat.season;

import com.aetherianartificer.pheno.data.Mods;

/** The season mods Pheno reads, and which one leads when several are installed. */
public final class SeasonMods {
    public static final String SERENE_MOD_ID = "sereneseasons";
    public static final String TFC_MOD_ID = "tfc";
    public static final String ECLIPTIC_MOD_ID = "eclipticseasons";

    private static volatile Boolean sereneApiStub;

    private SeasonMods() {}

    /**
     * The Serene Seasons API stub registers as {@code sereneseasons} and forwards to Ecliptic. When
     * it is present, Ecliptic is read directly so its solar terms survive.
     */
    public static boolean isSereneApiStub() {
        Boolean stub = sereneApiStub;
        if (stub == null) {
            try {
                Class.forName("com.teamtea.eclipticseasons_serene_compatibility.SereneCompatibility", false,
                        SeasonMods.class.getClassLoader());
                stub = true;
            } catch (ClassNotFoundException | LinkageError e) {
                stub = false;
            }
            sereneApiStub = stub;
        }
        return stub;
    }

    /** True when any season mod Pheno reads is installed. */
    public static boolean anyLoaded() {
        return Mods.isLoaded(TFC_MOD_ID) || Mods.isLoaded(SERENE_MOD_ID) || Mods.isLoaded(ECLIPTIC_MOD_ID);
    }
}
