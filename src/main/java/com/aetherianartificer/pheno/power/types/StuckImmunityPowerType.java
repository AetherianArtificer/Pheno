package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Makes a race move freely through blocks that would otherwise slow it ("stick" it), like a spider in a
 * cobweb. The listed blocks no longer apply their {@code makeStuckInBlock} drag to the entity, enforced by
 * {@code EntityStuckImmunityMixin} at that chokepoint. Generic so any "stuck" block can be listed (cobweb,
 * sweet berry bush, ...); server-side (villager movement runs there).
 *
 * <p>JSON: {@code { "type":"pheno:stuck_immunity", "blocks":["minecraft:cobweb"] }}</p>
 */
public final class StuckImmunityPowerType implements PowerType {

    public static final String KEY = "pheno:stuck_immunity";

    public record Instance(Set<ResourceLocation> blocks) implements PowerComponent {
        public Instance { blocks = Set.copyOf(blocks); }
        @Override public String typeKey() { return KEY; }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        Set<ResourceLocation> blocks = new LinkedHashSet<>();
        for (var element : GsonHelper.getAsJsonArray(json, "blocks", new JsonArray())) {
            ResourceLocation id = DataPackLang.parseId(element.getAsString());
            if (id != null) blocks.add(id);
        }
        if (blocks.isEmpty()) return null;
        return new Instance(blocks);
    }
}
