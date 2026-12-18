package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.data.DataPackLang;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.Conditions;
import com.aetherianartificer.pheno.power.PowerComponent;
import com.aetherianartificer.pheno.power.PowerType;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Multiplies dig speed against blocks matching a filter (block {@code tag} or {@code block}
 * id) -- the block-scoped complement to {@code pheno:modifier break_speed}, which folds
 * through the capability layer and cannot see the target block. An optional entity
 * {@code condition} gates it (e.g. only while the mainhand is empty).
 *
 * <p>JSON: {@code { "type":"pheno:block_break_speed", "tag":"minecraft:logs", "value":0.25 }}</p>
 */
public final class BlockBreakSpeedPowerType implements PowerType {

    public static final String KEY = "pheno:block_break_speed";

    public record Instance(@Nullable TagKey<Block> tag, @Nullable ResourceLocation blockId,
                           float value, @Nullable Condition condition, String conditionJson)
            implements PowerComponent {
        @Override public String typeKey() { return KEY; }
        public boolean matches(BlockState state) {
            if (tag != null && state.is(tag)) return true;
            return blockId != null && BuiltInRegistries.BLOCK.getOptional(blockId).map(state::is).orElse(false);
        }
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public PowerComponent parse(JsonObject json) {
        TagKey<Block> tag = null;
        ResourceLocation blockId = null;
        if (json.has("tag")) {
            ResourceLocation id = DataPackLang.parseId(GsonHelper.getAsString(json, "tag", ""));
            if (id != null) tag = TagKey.create(Registries.BLOCK, id);
        } else if (json.has("block")) {
            blockId = DataPackLang.parseId(GsonHelper.getAsString(json, "block", ""));
        }
        if (tag == null && blockId == null) return null;
        float value = GsonHelper.getAsFloat(json, "value", 1f);
        Condition condition = json.has("condition") ? Conditions.parse(json.get("condition")) : null;
        String conditionJson = json.has("condition") ? json.get("condition").toString() : "";
        return new Instance(tag, blockId, value, condition, conditionJson);
    }
}
