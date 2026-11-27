package com.aetherianartificer.pheno.climate;

import com.aetherianartificer.pheno.compat.season.Seasons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * The climate at a position. A host with a climate model (zones, seasonal and daily swings, ground
 * cover) answers first. Without one, Pheno reads what vanilla and the season mods know: the biome's
 * own temperature as the daily mean, the year's phase, falling and lying snow, and the terrain
 * overhead. Zones exist only with a host.
 */
public final class Climates {

    /** A climate zone: its id, its season kind ({@code four_seasons}, {@code wet_dry}, ...) and its swings. */
    public record Zone(ResourceLocation id, String seasonKind, float seasonalSwing, float humidity, float diurnalRange) {}

    public record Snow(boolean falling, boolean lying) {}

    /** A host's climate model. NaN, a negative depth or null from any method leaves that reading to Pheno. */
    public interface Host {
        @Nullable Zone zone(ServerLevel level, BlockPos pos);

        /** Today's mean air temperature in Celsius. */
        default float dailyMean(ServerLevel level, BlockPos pos) { return Float.NaN; }

        /** Today's seasonal offset in Celsius. */
        default float seasonal(ServerLevel level, BlockPos pos) { return Float.NaN; }

        /** The day/night offset now, in Celsius. */
        default float diurnal(ServerLevel level, BlockPos pos) { return Float.NaN; }

        /** Blocks of terrain overhead. */
        default int depth(ServerLevel level, BlockPos pos) { return -1; }

        /** Whether the position counts as underground at this depth. */
        default @Nullable Boolean underground(ServerLevel level, BlockPos pos, int depth) { return null; }

        default @Nullable Snow snow(ServerLevel level, BlockPos pos) { return null; }
    }

    /** Blocks that count as cover overhead: stone, soil, sand and ores, not what players build. */
    public static final TagKey<Block> TERRAIN = TagKey.create(Registries.BLOCK, ResourceLocation.tryParse("pheno:terrain"));

    /** At this much terrain overhead or more, the surface air no longer reaches. */
    public static final int SURFACE_LAYER = 3;

    private static final int MAX_WALK = 48;
    private static final float[] ANCHOR_BIOME = {-0.5f, 0.15f, 0.8f, 0.95f, 2.0f};
    private static final float[] ANCHOR_CELSIUS = {-12f, -3f, 13f, 24f, 26f};

    private static volatile @Nullable Host host;

    private Climates() {}

    public static void setHost(@Nullable Host model) {
        host = model;
    }

    public static @Nullable Zone zone(ServerLevel level, BlockPos pos) {
        Host h = host;
        return h == null ? null : h.zone(level, pos);
    }

    public static float dailyMean(ServerLevel level, BlockPos pos) {
        Host h = host;
        float v = h == null ? Float.NaN : h.dailyMean(level, pos);
        return Float.isFinite(v) ? v : biomeCelsius(level, pos);
    }

    public static float seasonal(ServerLevel level, BlockPos pos) {
        Host h = host;
        float v = h == null ? Float.NaN : h.seasonal(level, pos);
        return Float.isFinite(v) ? v : 0f;
    }

    public static float diurnal(ServerLevel level, BlockPos pos) {
        Host h = host;
        float v = h == null ? Float.NaN : h.diurnal(level, pos);
        return Float.isFinite(v) ? v : 0f;
    }

    /** The year's phase from the start of spring, 0 to 1; empty without a season mod. */
    public static java.util.OptionalDouble yearPhase(ServerLevel level) {
        return Seasons.phase(level);
    }

    public static int depth(ServerLevel level, BlockPos pos) {
        Host h = host;
        int v = h == null ? -1 : h.depth(level, pos);
        return v >= 0 ? v : terrainOverhead(level, pos);
    }

    public static boolean underground(ServerLevel level, BlockPos pos) {
        int depth = depth(level, pos);
        Host h = host;
        Boolean v = h == null ? null : h.underground(level, pos, depth);
        return v != null ? v : depth >= SURFACE_LAYER;
    }

    public static Snow snow(ServerLevel level, BlockPos pos) {
        Host h = host;
        Snow v = h == null ? null : h.snow(level, pos);
        if (v != null) return v;
        boolean sky = level.canSeeSky(pos);
        boolean falling = sky && level.isRaining() && level.getBiome(pos).value().hasPrecipitation()
                && !level.isRainingAt(pos);
        boolean lying = level.getBlockState(pos).is(BlockTags.SNOW) || level.getBlockState(pos.below()).is(BlockTags.SNOW);
        return new Snow(falling, lying);
    }

    /** The biome's base temperature on a Celsius scale: desert about 26, plains about 15, snowy plains -3. */
    public static float biomeCelsius(ServerLevel level, BlockPos pos) {
        return biomeToCelsius(level.getBiome(pos).value().getBaseTemperature());
    }

    static float biomeToCelsius(float biome) {
        int n = ANCHOR_BIOME.length;
        int i = 0;
        while (i < n - 2 && biome > ANCHOR_BIOME[i + 1]) i++;
        float b0 = ANCHOR_BIOME[i], b1 = ANCHOR_BIOME[i + 1];
        float c0 = ANCHOR_CELSIUS[i], c1 = ANCHOR_CELSIUS[i + 1];
        if (b1 == b0) return c0;
        return c0 + (biome - b0) * (c1 - c0) / (b1 - b0);
    }

    /** Natural blocks between the head and the open sky. Built blocks and air above the terrain are not cover. */
    static int terrainOverhead(ServerLevel level, BlockPos pos) {
        if (level.dimensionType().hasCeiling() || level.canSeeSky(pos)) return 0;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        int head = pos.getY() + 1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(pos.getX(), top - 1, pos.getZ());
        for (int steps = 0; cursor.getY() > head && steps < MAX_WALK; steps++, cursor.move(0, -1, 0)) {
            if (level.getBlockState(cursor).is(TERRAIN)) return cursor.getY() - head;
        }
        return 0;
    }
}
