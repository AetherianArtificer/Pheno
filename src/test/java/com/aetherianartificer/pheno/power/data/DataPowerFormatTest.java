package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.TestBootstrap;
import com.aetherianartificer.pheno.lang.compile.Diagnostics;
import com.aetherianartificer.pheno.power.PowerTypes;
import com.aetherianartificer.pheno.power.types.AttributePowerType;
import com.aetherianartificer.pheno.power.types.ResourcePowerType;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DataPowerFormatTest {

    @BeforeAll
    static void register() {
        TestBootstrap.ensure();
        PowerTypes.register(new AttributePowerType());
        PowerTypes.register(new ResourcePowerType());
    }

    private static JsonObject json(String raw) {
        return JsonParser.parseString(raw).getAsJsonObject();
    }

    private static ResourceLocation id(String raw) {
        return ResourceLocation.tryParse(raw);
    }

    @Test
    void powerFileParsesWithNameAndInlineResource() {
        List<DataPower> powers = DataPowerParser.parse(id("examplepack:sturdy"), json("""
                {"schema": "pheno:power/v1", "type": "pheno:attribute",
                 "attribute": "minecraft:generic.max_health", "amount": 4,
                 "display_name": "Sturdy", "category": "body",
                 "resources": {"grit": {"min": 0, "max": 10, "start_value": 5}}}
                """), Map.of(), new Diagnostics());
        assertEquals(2, powers.size());
        DataPower main = powers.get(0);
        assertEquals(id("examplepack:sturdy"), main.id());
        assertEquals("Sturdy", main.displayName().getString());
        assertEquals("body", main.category());
        assertEquals(List.of(id("examplepack:sturdy/grit")), main.companions());
        assertInstanceOf(AttributePowerType.Instance.class, main.component());
        DataPower grit = powers.get(1);
        assertEquals(id("examplepack:sturdy"), grit.parent());
        assertTrue(grit.definition().companion());
        assertInstanceOf(ResourcePowerType.Instance.class, grit.component());
    }

    @Test
    void wrongSchemaAndUnknownTypeFail() {
        assertThrows(IllegalArgumentException.class, () -> DataPowerParser.parse(id("examplepack:a"),
                json("{\"schema\": \"pheno:power/v9\", \"type\": \"pheno:attribute\", \"attribute\": \"minecraft:generic.armor\"}"),
                Map.of(), new Diagnostics()));
        assertThrows(IllegalArgumentException.class, () -> DataPowerParser.parse(id("examplepack:b"),
                json("{\"type\": \"examplepack:nothing\"}"), Map.of(), new Diagnostics()));
    }

    @Test
    void grantNeedsEntitiesAndPowers() {
        Map<ResourceLocation, DataPower> inline = new LinkedHashMap<>();
        assertThrows(IllegalArgumentException.class, () -> DataPowerLoaders.parseGrant(id("examplepack:g"),
                json("{\"powers\": [\"examplepack:sturdy\"]}"), Map.of(), new Diagnostics(), inline));
        assertThrows(IllegalArgumentException.class, () -> DataPowerLoaders.parseGrant(id("examplepack:g"),
                json("{\"entities\": [\"minecraft:player\"], \"powers\": []}"), Map.of(), new Diagnostics(), inline));
    }

    @Test
    void grantTakesIdsTagsAndInlinePowers() {
        Map<ResourceLocation, DataPower> inline = new LinkedHashMap<>();
        DataPowers.Grant grant = DataPowerLoaders.parseGrant(id("examplepack:night"), json("""
                {"entities": ["minecraft:player", "#minecraft:undead"],
                 "powers": ["examplepack:sturdy",
                            {"type": "pheno:attribute", "attribute": "minecraft:generic.armor", "amount": 2}]}
                """), Map.of(), new Diagnostics(), inline);
        assertEquals(List.of(id("examplepack:sturdy"), id("examplepack:night/1")), grant.powers());
        assertTrue(grant.types().contains(id("minecraft:player")));
        assertEquals(1, grant.tags().size());
        assertTrue(inline.containsKey(id("examplepack:night/1")));
    }
}
