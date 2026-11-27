package com.aetherianartificer.pheno.compat.season;

public enum Season {
    SPRING,
    SUMMER,
    AUTUMN,
    WINTER;

    public String translationKey() {
        return switch (this) {
            case SPRING -> "pheno.season.spring";
            case SUMMER -> "pheno.season.summer";
            case AUTUMN -> "pheno.season.autumn";
            case WINTER -> "pheno.season.winter";
        };
    }
}
