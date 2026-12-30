package com.aetherianartificer.pheno.client;

import com.aetherianartificer.pheno.ability.Ability;
import com.aetherianartificer.pheno.client.input.SyntheticKey;
import com.aetherianartificer.pheno.client.wheel.AbilityWheelScreen;
import com.aetherianartificer.pheno.client.wheel.ClientAbilityLoadout;
import com.aetherianartificer.pheno.trigger.KeyPressC2SPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import org.lwjgl.glfw.GLFW;

/** The ability wheel's key and the keys for its slots. */
public final class PhenoKeys {
    /** Names from before the wheel moved here, kept so that bindings players already set still work. */
    private static final String PREFIX = "ancestral_roots.key.";
    public static final String CATEGORY = "pheno.key.category";

    /** Opens the ability wheel while held. */
    public static final KeyMapping WHEEL = key("wheel", InputConstants.UNKNOWN.getValue());
    /** Held with the wheel open, these show its second and third sets. */
    public static final KeyMapping LAYER_SECOND = key("layer_second", GLFW.GLFW_KEY_LEFT_SHIFT);
    public static final KeyMapping LAYER_THIRD = key("layer_third", GLFW.GLFW_KEY_LEFT_CONTROL);

    /** One key per slot in the wheel's first set. */
    public static final int ABILITY_KEYS = 8;
    public static final KeyMapping[] ABILITIES = new KeyMapping[ABILITY_KEYS];

    static {
        for (int i = 0; i < ABILITY_KEYS; i++) ABILITIES[i] = key("ability" + (i + 1), InputConstants.UNKNOWN.getValue());
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping(PREFIX + name, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    private PhenoKeys() {}

    /** The remappable key for a 1-based ability slot, or null when the slot is out of range. */
    public static KeyMapping abilityKey(int slot) {
        return slot >= 1 && slot <= ABILITY_KEYS ? ABILITIES[slot - 1] : null;
    }

    private static boolean wheelPrevDown = false;
    /** When the wheel key went down, so a quick tap can be told from a deliberate hold. */
    private static long wheelPressedAt = 0L;
    private static final long TAP_MS = 220L;

    public static boolean isHeld(Minecraft mc, KeyMapping mapping) {
        if (mc == null || mc.getWindow() == null || mapping == null) return false;
        InputConstants.Key bound = mapping.getKey();
        if (bound == null || bound.getValue() == InputConstants.UNKNOWN.getValue()) return false;
        long handle = mc.getWindow().getWindow();
        if (bound.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, bound.getValue())
                    == GLFW.GLFW_PRESS;
        }
        return InputConstants.isKeyDown(handle, bound.getValue());
    }

    public static String keyName(KeyMapping mapping) {
        return mapping == null ? "" : mapping.getTranslatedKeyMessage().getString();
    }

    private static boolean wheelKeyDown(Minecraft mc) {
        return isHeld(mc, WHEEL);
    }

    private static void tickWheel(Minecraft mc) {
        boolean down = wheelKeyDown(mc);
        if (down == wheelPrevDown) return;
        wheelPrevDown = down;
        if (down) {
            wheelPressedAt = Util.getMillis();
            streamSlot = 0;
            if (mc.screen == null && mc.player != null) {
                mc.setScreen(new AbilityWheelScreen());
            }
            return;
        }
        if (!(mc.screen instanceof AbilityWheelScreen wheel)) {
            return;
        }
        // A tap repeats the last ability without you ever aiming.
        if (wheel.aimingAtNothing() && Util.getMillis() - wheelPressedAt <= TAP_MS) {
            int repeat = ClientAbilityLoadout.lastUsedSlot();
            if (repeat > 0) {
                AbilityWheelScreen.fire(repeat);
            }
        } else {
            wheel.select();
        }
        wheel.onClose();
    }

    // When each held ability key may ask again.
    private static final long[] HELD_NEXT = new long[64];
    // A held ability fired from the wheel: which slot streams, and until when. Opening the wheel again stops it.
    private static final int STREAM_TICKS = 40;
    private static int streamSlot;
    private static long streamUntil;

    /** Keeps a held ability going for a while after the wheel fired it. */
    public static void stream(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        streamSlot = slot;
        streamUntil = mc.level.getGameTime() + STREAM_TICKS;
        if (slot >= 1 && slot <= HELD_NEXT.length) {
            var entry = ClientAbilityLoadout.slot(slot);
            HELD_NEXT[slot - 1] = mc.level.getGameTime() + Math.max(1, entry == null ? 1 : entry.cooldownTicks());
        }
    }

    private static void tickStream(Minecraft mc) {
        if (streamSlot <= 0 || mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        if (now >= streamUntil || streamSlot > HELD_NEXT.length) {
            streamSlot = 0;
            return;
        }
        var entry = ClientAbilityLoadout.slot(streamSlot);
        if (entry == null || !entry.hold()) {
            streamSlot = 0;
            return;
        }
        if (now >= HELD_NEXT[streamSlot - 1]
                && ClientAbilityLoadout.isReady(entry)) {
            HELD_NEXT[streamSlot - 1] = now + Math.max(1, entry.cooldownTicks());
            AbilityWheelScreen.dispatch(streamSlot);
        }
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        // Releases any borrowed binding whose hold has run out, before anything presses a new one.
        SyntheticKey.tick();
        tickWheel(mc);
        tickStream(mc);
        for (int i = 0; i < ABILITIES.length; i++) {
            int slot = i + 1;
            while (ABILITIES[i].consumeClick()) {
                if (mc.player == null || mc.screen != null) continue;
                ClientAbilityLoadout.rememberUsed(slot);
                AbilityWheelScreen.dispatch(slot);
            }
            // A held ability goes again whenever it's ready, for as long as its key stays down.
            if (slot <= HELD_NEXT.length && ABILITIES[i].isDown() && mc.player != null && mc.screen == null) {
                var entry = ClientAbilityLoadout.slot(slot);
                if (entry != null && entry.hold()
                        && ClientAbilityLoadout.isReady(entry)
                        && mc.level != null && mc.level.getGameTime() >= HELD_NEXT[i]) {
                    HELD_NEXT[i] = mc.level.getGameTime() + Math.max(1, entry.cooldownTicks());
                    streamSlot = 0;
                    AbilityWheelScreen.dispatch(slot);
                }
            }
        }

        tryGlide(mc);

        // Watch the vanilla keys without consuming them, so movement still gets them.
        boolean active = mc.player != null && mc.screen == null;
        for (int i = 0; i < PRESS_KEYS.length; i++) {
            KeyMapping mapping = pressKey(mc, PRESS_KEYS[i]);
            boolean down = active && mapping != null && mapping.isDown();
            if (down && !PRESS_PREV[i]) sendKeyPress(PRESS_KEYS[i]);
            PRESS_PREV[i] = down;
        }
    }

    private static boolean jumpWasDown;

    /** Vanilla only asks to glide while wearing an elytra, so anyone who glides without one has to ask here. */
    private static void tryGlide(Minecraft mc) {
        var player = mc.player;
        if (player == null) { jumpWasDown = false; return; }
        boolean down = mc.screen == null && mc.options.keyJump.isDown();
        boolean freshPress = down && !jumpWasDown;
        jumpWasDown = down;
        // A fresh jump press in the air, or a permanent glider would deploy on every held jump.
        if (!freshPress) return;
        if (player.onGround() || player.isFallFlying() || player.isInWater()
                || player.getAbilities().flying || player.getDeltaMovement().y >= 0.0) {
            return;
        }
        if (!ClientPowers.view().isActive(player, Ability.ELYTRA_FLIGHT)) {
            return;
        }
        player.connection.send(new ServerboundPlayerCommandPacket(
                player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
    }

    /** Vanilla keys observable by a {@code press} trigger; those with their own server signal stay out. */
    private static final String[] PRESS_KEYS = {"jump", "sneak", "sprint"};
    private static final boolean[] PRESS_PREV = new boolean[PRESS_KEYS.length];

    private static KeyMapping pressKey(Minecraft mc, String name) {
        return switch (name) {
            case "jump" -> mc.options.keyJump;
            case "sneak" -> mc.options.keyShift;
            case "sprint" -> mc.options.keySprint;
            default -> null;
        };
    }

    private static void sendKeyPress(String key) {
        KeyPressC2SPayload payload =
                new KeyPressC2SPayload(key);
        //? if neoforge {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
        //?} else {
        /*com.aetherianartificer.pheno.PhenoNetwork.sendToServer(payload);
        *///?}
    }
}
