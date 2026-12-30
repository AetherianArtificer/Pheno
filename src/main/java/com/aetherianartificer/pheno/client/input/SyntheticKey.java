package com.aetherianartificer.pheno.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Presses another mod's keybind on the player's behalf. */
public final class SyntheticKey {

    private SyntheticKey() {}

    /** Held for two ticks: one is enough to miss a mod whose tick handler runs before ours. */
    private static final int HOLD_TICKS = 2;

    private static final Map<String, KeyMapping> BY_NAME = new LinkedHashMap<>();
    private static final Map<KeyMapping, Integer> HELD = new LinkedHashMap<>();

    private static Field clickCount;
    private static boolean clickCountResolved;

    /** Presses the binding with this translation key, e.g. {@code key.irons_spellbooks.spell_quick_cast_1}. */
    public static boolean press(String name) {
        KeyMapping mapping = find(name);
        if (mapping == null) return false;
        // A move that rides on a jump (Werewolves' leap) only fires with Jump held as well.
        if (RIDES_ON_JUMP.contains(name)) hold(Minecraft.getInstance().options.keyJump);
        hold(mapping);
        bumpClickCount(mapping);
        postKeyEvent(mapping);
        return true;
    }

    /** Bindings whose mod only acts on them with Jump down, as their own key handler checks. */
    private static final Set<String> RIDES_ON_JUMP = Set.of("keys.werewolves.leap");

    private static void hold(KeyMapping mapping) {
        mapping.setDown(true);
        HELD.put(mapping, HOLD_TICKS);
    }

    /**
     * Sends the key event a real press makes, for mods that only look at their keys when one arrives
     * (Werewolves reads Leap and Bite this way).
     */
    private static void postKeyEvent(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        int code = key == null || key.getType() != InputConstants.Type.KEYSYM
                ? InputConstants.UNKNOWN.getValue() : key.getValue();
        try {
            //? if neoforge {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.InputEvent.Key(
                    code, 0, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0));
            //?} else {
            /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.client.event.InputEvent.Key(
                    code, 0, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0));
            *///?}
        } catch (RuntimeException ignored) {
            // A listener that failed on a press it did not expect; the binding is still held down.
        }
    }

    /** Releases anything whose hold has run out. */
    public static void tick() {
        if (HELD.isEmpty()) return;
        HELD.entrySet().removeIf(entry -> {
            if (entry.getValue() > 1) {
                entry.setValue(entry.getValue() - 1);
                return false;
            }
            entry.getKey().setDown(false);
            return true;
        });
    }

    /** Every binding registered by anyone, by translation key. */
    private static KeyMapping find(String name) {
        if (name == null || name.isEmpty()) return null;
        KeyMapping cached = BY_NAME.get(name);
        if (cached != null) return cached;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) return null;
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (name.equals(mapping.getName())) {
                BY_NAME.put(name, mapping);
                return mapping;
            }
        }
        return null;
    }

    /** Bumps one mapping's private click counter, for the {@code consumeClick()} readers. */
    private static void bumpClickCount(KeyMapping mapping) {
        if (!clickCountResolved) {
            clickCountResolved = true;
            clickCount = resolveClickCount();
        }
        if (clickCount == null) return;
        try {
            clickCount.setInt(mapping, clickCount.getInt(mapping) + 1);
        } catch (IllegalAccessException ignored) {
            clickCount = null;
        }
    }

    private static Field resolveClickCount() {
        try {
            Field named = KeyMapping.class.getDeclaredField("clickCount");
            named.setAccessible(true);
            return named;
        } catch (NoSuchFieldException | RuntimeException ignored) {
            // Remapped name: take the only non-static int the class declares.
        }
        Field only = null;
        for (Field field : KeyMapping.class.getDeclaredFields()) {
            if (field.getType() != int.class || Modifier.isStatic(field.getModifiers())) continue;
            if (only != null) return null;
            only = field;
        }
        if (only == null) return null;
        try {
            only.setAccessible(true);
            return only;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /** Dropped on disconnect: bindings survive a world change, a stuck held key must not. */
    public static void clear() {
        for (KeyMapping mapping : HELD.keySet()) mapping.setDown(false);
        HELD.clear();
    }
}
