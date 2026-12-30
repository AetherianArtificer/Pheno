package com.aetherianartificer.pheno.client.input;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.assign.Assignable;
import com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload;
import com.aetherianartificer.pheno.client.PhenoKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Every keybind registered by anyone, offered as something you can put on the wheel. */
public final class KeybindAssignables {

    private KeybindAssignables() {}

    /** Bindings live under our namespace with the binding's own translation key as the path. */
    public static ResourceLocation idOf(KeyMapping mapping) {
        // "keybind/" and then the binding's own name, whatever its mod calls it ("key.", "keys.", ...).
        return mapping == null ? null
                : ResourceLocation.tryBuild(Pheno.MOD_ID, PREFIX + mapping.getName());
    }

    /** Marks a keybind id, so any binding name round-trips, not only those that start "key.". */
    public static final String PREFIX = "keybind/";
    /** Slots filled while the wheel was in Ancestral Roots carry its namespace. */
    private static final List<String> NAMESPACES = List.of(Pheno.MOD_ID, "ancestral_roots");

    /** The binding an id refers to, or empty when the id is not one of ours. */
    public static String keyOf(String id) {
        ResourceLocation parsed = id == null ? null : ResourceLocation.tryParse(id);
        if (parsed == null || !NAMESPACES.contains(parsed.getNamespace())) return "";
        String path = parsed.getPath();
        if (path.startsWith(PREFIX)) return path.substring(PREFIX.length());
        // Slots saved before the prefix: a binding named "key.<mod>.<what>".
        return path.startsWith("key.") ? path : "";
    }

    /** Everything assignable, grouped by the binding's own category. */
    public static List<AbilityLoadoutS2CPayload.Option> options(java.util.Collection<String> offered) {
        Minecraft mc = Minecraft.getInstance();
        List<AbilityLoadoutS2CPayload.Option> out = new ArrayList<>();
        if (mc == null || mc.options == null) return out;
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping == null) continue;
            String category = mapping.getCategory();
            if (category != null && category.equals(PhenoKeys.CATEGORY)) continue;
            if (!usable(mapping.getName(), offered)) continue;
            ResourceLocation id = idOf(mapping);
            if (id == null) continue;
            KeybindDetails.Detail pack = KeybindDetails.of(mapping.getName());
            KeybindDetails.Detail live = LiveKeybinds.resolve(mapping.getName());
            out.add(new AbilityLoadoutS2CPayload.Option(
                    id.toString(),
                    nameOf(mapping, pack, live),
                    KeybindDetails.pick(iconOf(pack, live), guessIcon(mapping.getName())),
                    sourceOf(mapping.getName(), pack, category),
                    false,
                    0, 0, "",
                    Assignable.Kind.KEYBIND.ordinal(), 0, 0, ""));
        }
        return out;
    }

    /** The mod that owns a binding, from its own translation key. */
    private static String modNameOf(String keybind) {
        String[] parts = keybind.split("\\.");
        if (parts.length < 3 || !("key".equals(parts[0]) || "keys".equals(parts[0]))) return "";
        String modId = parts[1];
        //? if neoforge {
        return net.neoforged.fml.ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse("");
        //?} else {
        /*return net.minecraftforge.fml.ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse("");
        *///?}
    }

    private static String iconOf(KeybindDetails.Detail pack, KeybindDetails.Detail live) {
        return KeybindDetails.pick(live.icon(), pack.icon());
    }

    /**
     * Art for a binding no pack describes: the owning mod's own action icon of the same name, when it ships
     * one ({@code keys.werewolves.leap} finds {@code werewolves:textures/actions/leap.png}, the art
     * Vampirism and its addons draw on their own action wheel).
     */
    private static String guessIcon(String keybind) {
        ResourceLocation action = frontedAction(keybind);
        return action == null ? "" : action.getNamespace() + ":textures/actions/" + action.getPath() + ".png";
    }

    /**
     * The faction move a binding fronts: {@code keys.werewolves.bite} is {@code werewolves:bite} when its
     * mod ships action art of that name.
     */
    private static ResourceLocation frontedAction(String keybind) {
        String[] parts = keybind.split("\\.");
        if (parts.length < 3) return null;
        ResourceLocation action = ResourceLocation.tryBuild(parts[1], parts[parts.length - 1]);
        ResourceLocation art = ResourceLocation.tryBuild(parts[1], "textures/actions/" + parts[parts.length - 1] + ".png");
        Minecraft mc = Minecraft.getInstance();
        if (action == null || art == null || mc == null) return null;
        return mc.getResourceManager().getResource(art).isPresent() ? action : null;
    }

    /** Whether a binding is for this player. */
    public static boolean usable(String keybind, java.util.Collection<String> offered) {
        ResourceLocation action = frontedAction(keybind);
        return action == null || (!offered.contains(action.toString()) && hasFaction(action, offered));
    }

    /** Whether a binding already on the wheel still works: a faction move's key needs the faction. */
    public static boolean stillUsable(String keybind, java.util.Collection<String> offered) {
        ResourceLocation action = frontedAction(keybind);
        return action == null || hasFaction(action, offered);
    }

    private static boolean hasFaction(ResourceLocation action, java.util.Collection<String> offered) {
        String prefix = action.getNamespace() + ":";
        for (String id : offered) if (id.startsWith(prefix)) return true;
        return false;
    }

    /** A pack's heading, else the owning mod's name, else the binding's own category. */
    private static String sourceOf(String keybind, KeybindDetails.Detail pack, String category) {
        return KeybindDetails.pick(pack.source(), KeybindDetails.pick(modNameOf(keybind),
                Component.translatable(category == null ? "" : category).getString()));
    }

    private static String nameOf(KeyMapping mapping, KeybindDetails.Detail pack,
                                 KeybindDetails.Detail live) {
        return KeybindDetails.pick(live.name(), KeybindDetails.pick(pack.name(),
                Component.translatable(mapping.getName()).getString()));
    }

    /** Fills in a slot the server could only pass through, since only we can name a binding. */
    public static AbilityLoadoutS2CPayload.Entry resolve(AbilityLoadoutS2CPayload.Entry entry) {
        String key = keyOf(entry.id());
        if (key.isEmpty()) return entry;
        Minecraft mc = Minecraft.getInstance();
        KeybindDetails.Detail pack = KeybindDetails.of(key);
        KeybindDetails.Detail live = LiveKeybinds.resolve(key);
        String name = KeybindDetails.pick(live.name(),
                KeybindDetails.pick(pack.name(), Component.translatable(key).getString()));
        String category = "";
        if (mc != null && mc.options != null) {
            for (KeyMapping mapping : mc.options.keyMappings) {
                if (key.equals(mapping.getName())) {
                    category = mapping.getCategory() == null ? "" : mapping.getCategory();
                    break;
                }
            }
        }
        String source = sourceOf(key, pack, category);
        return new AbilityLoadoutS2CPayload.Entry(entry.slot(), entry.id(), name,
                KeybindDetails.pick(iconOf(pack, live), guessIcon(key)), false, false, entry.cooldownTicks(), entry.readyAt(),
                0, "", Assignable.Kind.KEYBIND.ordinal(), key, source, 0, 0);
    }
}
