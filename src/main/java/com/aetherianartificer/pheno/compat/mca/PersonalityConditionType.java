package com.aetherianartificer.pheno.compat.mca;

import com.aetherianartificer.pheno.compat.mca.McaPersonalityCompat;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.util.GsonHelper;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Matches a villager's MCA base personality, a host's exact data-pack personality, or either. Without
 * a host there is no exact personality, so {@code exact} never matches and {@code either} is the base.
 */
public final class PersonalityConditionType implements ConditionType {
    public static final String KEY = "pheno:personality";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Condition parse(JsonObject json) {
        Set<String> wanted = new LinkedHashSet<>();
        JsonElement value = json.get("personality");
        if (value == null) return null;
        if (value.isJsonArray()) {
            for (JsonElement entry : value.getAsJsonArray()) {
                if (entry.isJsonPrimitive()) wanted.add(normalize(entry.getAsString()));
            }
        } else if (value.isJsonPrimitive()) {
            wanted.add(normalize(value.getAsString()));
        }
        if (wanted.isEmpty()) return null;
        String match = GsonHelper.getAsString(json, "match", "either").toLowerCase(java.util.Locale.ROOT);
        if (!match.equals("exact") && !match.equals("base") && !match.equals("either")) return null;
        return ctx -> {
            if (!(ctx.entity() instanceof VillagerEntityMCA villager)) return false;
            String exact = normalize(host.exact(villager));
            String base = normalize(McaPersonalityCompat.id(
                    villager.getVillagerBrain().getPersonality()));
            if (base.equals("mca:unassigned")) {
                String resolved = host.baseOf(exact);
                if (resolved != null) base = normalize(resolved);
            }
            return switch (match) {
                case "exact" -> !exact.isEmpty() && wanted.contains(exact);
                case "base" -> wanted.contains(base);
                default -> (!exact.isEmpty() && wanted.contains(exact)) || wanted.contains(base);
            };
        };
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) return "";
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.indexOf(':') < 0 ? "mca:" + normalized : normalized;
    }

    /** A host with its own data-pack personalities layered over MCA's. */
    public interface Host {
        /** The villager's exact personality id, or empty. */
        default String exact(VillagerEntityMCA villager) {
            return "";
        }

        /** The MCA base personality id an exact personality maps to, or null. */
        default String baseOf(String exact) {
            return null;
        }
    }

    private static volatile Host host = new Host() {};

    public static void setHost(Host replacement) {
        host = replacement == null ? new Host() {} : replacement;
    }
}
