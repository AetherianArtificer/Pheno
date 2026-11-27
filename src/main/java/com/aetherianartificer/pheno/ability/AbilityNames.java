package com.aetherianartificer.pheno.ability;

import com.aetherianartificer.pheno.power.PowerDefinitions;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * What to call a slotted ability, and what to draw for it.
 *
 * <p>One id space, two registries behind it. A career ability's power is keyed by its SKILL id and a
 * Root ability's by its GENE id (see {@code SkillPowerSource} and {@code GenePowerSource}), so a
 * slot holds an id that could belong to either. Everything that has to name a slot needs this same
 * two-step, which is why it is here rather than inlined at each call site.</p>
 */
public final class AbilityNames {

    private AbilityNames() {}

    /**
     * The authored name, from whichever registry owns the id.
     *
     * <p>The gene lookup was missing, so every Root ability fell through to {@code prettify} and
     * arrived as its own id with the underscores taken out &mdash; "Deepwood gnome vanish unveil".
     * Genes carry a {@code display_name} like everything else; nothing had ever asked for it.</p>
     */
    public static String display(ResourceLocation id) {
        if (id == null) return "";
        PowerDefinitions.Definition def = PowerDefinitions.byId(id);
        if (def != null && def.displayName() != null) return def.displayName().getString();
        String key = "townstead.gene." + id.getPath();
        if (Language.getInstance().has(key)) return Component.translatable(key).getString();
        return prettify(id.getPath());
    }

    /** The authored flavour text for an ability, or empty. */
    public static Component description(ResourceLocation id) {
        if (id == null) return Component.empty();
        PowerDefinitions.Definition def = PowerDefinitions.byId(id);
        return def != null && def.description() != null ? def.description() : Component.empty();
    }

    /** The item a slot draws, or empty when nothing authored one. */
    public static String icon(ResourceLocation id) {
        if (id == null) return "";
        PowerDefinitions.Definition def = PowerDefinitions.byId(id);
        return def != null && def.icon() != null ? def.icon().toString() : "";
    }

    /**
     * Two letters to draw when nothing authored an icon.
     *
     * <p>NOT a shared fallback sprite. One symbol for every Root ability would make a grid of sixty
     * identical cells, which is exactly the failure the grid was meant to fix &mdash; it would stop
     * looking broken without becoming any more scannable. Initials are derived from the name, so
     * every cell differs, and they degrade to something readable rather than to a shrug.</p>
     *
     * <p>Takes the first letter of each of the last two words, so "Deepwood gnome vanish" reads GV
     * rather than DG: the distinguishing part of these names is almost always at the end.</p>
     */
    public static String initials(ResourceLocation id) {
        return initialsOf(display(id));
    }

    /**
     * The same, from a name the caller already has.
     *
     * <p>A pure string function so the CLIENT can call it. Datapack registries are a server-side
     * thing, and the wheel already receives every name it draws.</p>
     */
    public static String initialsOf(String name) {
        if (name == null || name.isEmpty()) return "";
        String[] words = name.trim().split("\\s+");
        // A trailing NUMBER is the distinguishing part, so it wins over initials. "Quick Cast Slot
        // 01" through "... 15" all reduce to "S0" otherwise, which is fifteen identical cells on a
        // surface whose whole job is telling them apart.
        String last = words[words.length - 1];
        if (words.length > 1 && last.chars().allMatch(Character::isDigit)) {
            return last.length() <= 2 ? last : last.substring(last.length() - 2);
        }
        if (words.length == 1) {
            return words[0].substring(0, Math.min(2, words[0].length())).toUpperCase(
                    java.util.Locale.ROOT);
        }
        String first = words[words.length - 2].substring(0, 1);
        String second = words[words.length - 1].substring(0, 1);
        return (first + second).toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * Where an ability came from, as a heading the picker can group under.
     *
     * <p>The catalog that defines the id names its source (a career ability answers with its
     * profession); anything else falls under the default heading.</p>
     */
    public static String source(ResourceLocation id) {
        PowerDefinitions.Definition def = PowerDefinitions.byId(id);
        if (def != null && def.source() != null) return def.source();
        return Component.translatable("pheno.ability.source.root").getString();
    }

    /**
     * A cost resource's own short name: "Veil", not "Deepwood gnome vanish veil".
     *
     * <p>A resource is a COMPANION gene scoped under the ability that owns it, so its id repeats
     * that ability's whole name before saying anything new. Prettifying the full path therefore
     * produced a cost line that restated the thing you were already looking at. The companion is
     * registered with its final segment as a display name, so asking the gene registry gives the one
     * word that matters; the path fallback trims to that segment for the same reason.</p>
     */
    public static String resource(ResourceLocation id) {
        if (id == null) return "";
        String key = "townstead.resource." + id.getPath();
        if (Language.getInstance().has(key)) return Component.translatable(key).getString();
        PowerDefinitions.Definition def = PowerDefinitions.byId(id);
        if (def != null && def.displayName() != null) {
            return prettify(def.displayName().getString());
        }
        String path = id.getPath();
        int cut = path.lastIndexOf('/');
        return prettify(cut >= 0 && cut < path.length() - 1 ? path.substring(cut + 1) : path);
    }

    private static String prettify(String path) {
        String spaced = path.replace('_', ' ').replace('/', ' ');
        return spaced.isEmpty() ? spaced
                : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
