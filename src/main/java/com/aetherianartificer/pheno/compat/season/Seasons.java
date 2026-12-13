package com.aetherianartificer.pheno.compat.season;

import com.aetherianartificer.pheno.data.Mods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

/**
 * Today's season, read straight from the installed season mod, in the order Townstead's calendar
 * picks them: TerraFirmaCraft, then Serene Seasons (unless it is Ecliptic's stub), then Ecliptic
 * Seasons. Without one there is no season.
 */
public final class Seasons {

    /** Whether a position is in its wet or dry phase, for climates that have one; empty when it has none. */
    public interface WetDry {
        Optional<Boolean> wet(ServerLevel level, BlockPos pos);
    }

    /** A host's own calendar, which then answers for the season and the year's phase. */
    public interface Host {
        Optional<Season> current(ServerLevel level);

        java.util.OptionalDouble phase(ServerLevel level);
    }

    private static volatile Host host;

    private static volatile WetDry wetDry = (level, pos) -> Optional.empty();

    private Seasons() {}

    public static void setHost(Host calendar) {
        host = calendar;
    }

    public static Optional<Season> current(ServerLevel level) {
        if (level == null) return Optional.empty();
        Host h = host;
        if (h != null) return h.current(level);
        if (Mods.isLoaded(SeasonMods.TFC_MOD_ID)) {
            Optional<Season> tfc = TfcBridge.currentState(level).map(TfcBridge.TfcState::season);
            if (tfc.isPresent()) return tfc;
        }
        if (Mods.isLoaded(SeasonMods.SERENE_MOD_ID) && !SeasonMods.isSereneApiStub()) {
            Optional<Season> serene = SereneBridge.currentSeason(level);
            if (serene.isPresent()) return serene;
        }
        if (Mods.isLoaded(SeasonMods.ECLIPTIC_MOD_ID)) {
            return EclipticBridge.currentSeason(level);
        }
        return Optional.empty();
    }

    /**
     * Lets a host with a climate model say where wet and dry seasons apply (for example, by climate
     * zone). Without one, {@code wet} and {@code dry} never match.
     */
    public static void setWetDry(WetDry source) {
        wetDry = source == null ? (level, pos) -> Optional.empty() : source;
    }

    public static Optional<Boolean> wet(ServerLevel level, BlockPos pos) {
        return wetDry.wet(level, pos);
    }

    /**
     * How far through the year the season mod is, from 0 at the start of spring to 1, including the
     * fraction of today. Read in Townstead's calendar order: TerraFirmaCraft, then Ecliptic Seasons,
     * then Serene Seasons. Empty without a season mod.
     */
    public static java.util.OptionalDouble phase(ServerLevel level) {
        if (level == null) return java.util.OptionalDouble.empty();
        Host h = host;
        if (h != null) return h.phase(level);
        double dayFraction = Math.floorMod(level.getDayTime(), 24000L) / 24000.0;
        if (Mods.isLoaded(SeasonMods.TFC_MOD_ID)) {
            var tfc = TfcBridge.currentState(level);
            if (tfc.isPresent()) {
                int year = 12 * tfc.get().daysInMonth();
                long fromSpring = tfc.get().absDay() - (long) TfcBridge.springStartMonth() * tfc.get().daysInMonth();
                return java.util.OptionalDouble.of(cyclePhase(fromSpring, dayFraction, year));
            }
        }
        if (Mods.isLoaded(SeasonMods.ECLIPTIC_MOD_ID)) {
            var ecliptic = EclipticBridge.currentState(level);
            if (ecliptic.isPresent() && ecliptic.get().season() != null) {
                return java.util.OptionalDouble.of(cyclePhase(ecliptic.get().absDay(), dayFraction,
                        24 * ecliptic.get().termLength()));
            }
        }
        if (Mods.isLoaded(SeasonMods.SERENE_MOD_ID) && !SeasonMods.isSereneApiStub()) {
            if (SereneBridge.currentState(level).isPresent()) return SereneBridge.phase(level);
        }
        return java.util.OptionalDouble.empty();
    }

    static double cyclePhase(long day, double dayFraction, int yearDays) {
        if (yearDays <= 0) return 0;
        return (Math.floorMod(day, (long) yearDays) + Math.max(0, Math.min(1, dayFraction))) / yearDays;
    }
}
