package com.aetherianartificer.pheno.client.wheel;

import com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload;

import java.util.LinkedHashMap;
import java.util.Map;

/** The local player's prepared ability slots, as last sent by the server. */
public final class ClientAbilityLoadout {

    private ClientAbilityLoadout() {}

    private static final Map<Integer, AbilityLoadoutS2CPayload.Entry> BY_SLOT = new LinkedHashMap<>();
    private static java.util.List<AbilityLoadoutS2CPayload.Option> available = java.util.List.of();

    /** The last payload, kept so local detail can be re-resolved without asking the server again. */
    private static AbilityLoadoutS2CPayload last;

    /** Re-runs the client-side half: pack overrides and live mod lookups. */
    public static void refreshLocal() {
        if (last != null) accept(last);
    }

    public static void accept(AbilityLoadoutS2CPayload payload) {
        last = payload;
        BY_SLOT.clear();
        java.util.Set<String> offered = new java.util.HashSet<>();
        for (AbilityLoadoutS2CPayload.Option option : payload.available()) offered.add(option.id());
        for (AbilityLoadoutS2CPayload.Entry entry : payload.entries()) {
            String key = com.aetherianartificer.pheno.client.input.KeybindAssignables.keyOf(entry.id());
            if (!key.isEmpty() && !com.aetherianartificer.pheno.client.input.KeybindAssignables.stillUsable(key, offered)) continue;
            BY_SLOT.put(entry.slot(),
                    com.aetherianartificer.pheno.client.input.KeybindAssignables.resolve(entry));
        }
        java.util.List<AbilityLoadoutS2CPayload.Option> merged =
                new java.util.ArrayList<>(payload.available());
        merged.addAll(com.aetherianartificer.pheno.client.input.KeybindAssignables.options(offered));
        available = java.util.List.copyOf(merged);
    }

    /** Cooldowns for the actions the client performs, which the server never hears about. */
    private static final Map<String, Long> LOCAL_READY = new LinkedHashMap<>();

    /** Starts a local cooldown, in game time, after a client-performed press. */
    public static void startLocalCooldown(String id, int ticks) {
        if (id == null || id.isEmpty() || ticks <= 0) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null) return;
        LOCAL_READY.put(id, mc.level.getGameTime() + ticks);
    }

    /** When this entry is next usable, taking the later of what the server said and what we performed ourselves. */
    public static long readyAt(AbilityLoadoutS2CPayload.Entry entry) {
        if (entry == null) return 0L;
        return Math.max(entry.readyAt(), LOCAL_READY.getOrDefault(entry.id(), 0L));
    }

    public static boolean isReady(AbilityLoadoutS2CPayload.Entry entry) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.level == null || readyAt(entry) <= mc.level.getGameTime();
    }

    private static int lastUsedSlot = 0;

    /** The last slot fired, so a tap of the wheel key can repeat it without drawing anything. */
    public static void rememberUsed(int slot) {
        lastUsedSlot = slot;
    }

    /** The last slot fired, or 0 when nothing has been fired or it is no longer filled. */
    public static int lastUsedSlot() {
        return BY_SLOT.containsKey(lastUsedSlot) ? lastUsedSlot : 0;
    }

    /** Everything the player could prepare, in the order the server listed it. */
    public static java.util.List<AbilityLoadoutS2CPayload.Option> available() {
        return available;
    }

    /** The current arrangement as plain ids, ready to be edited and sent back. */
    public static Map<Integer, net.minecraft.resources.ResourceLocation> arrangement() {
        Map<Integer, net.minecraft.resources.ResourceLocation> out = new LinkedHashMap<>();
        for (Map.Entry<Integer, AbilityLoadoutS2CPayload.Entry> entry : BY_SLOT.entrySet()) {
            net.minecraft.resources.ResourceLocation id =
                    net.minecraft.resources.ResourceLocation.tryParse(entry.getValue().id());
            if (id != null) out.put(entry.getKey(), id);
        }
        return out;
    }

    public static AbilityLoadoutS2CPayload.Entry slot(int slot) {
        return BY_SLOT.get(slot);
    }

    public static boolean isEmpty() {
        return BY_SLOT.isEmpty();
    }

    /** Dropped on disconnect so a second world never opens showing the first one's abilities. */
    public static void clear() {
        last = null;
        BY_SLOT.clear();
        available = java.util.List.of();
        LOCAL_READY.clear();
        lastUsedSlot = 0;
    }
}
