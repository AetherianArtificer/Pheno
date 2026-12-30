package com.aetherianartificer.pheno.need;

import com.aetherianartificer.pheno.api.v1.Needs.Need;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeedDefinitionTest {
    private static final ResourceLocation ID = ResourceLocation.tryParse("test:hunger");

    private static NeedDefinition parse(String fields) {
        return NeedDefinition.parse(ID, JsonParser.parseString(
                "{\"schema\":\"pheno:need/v1\",\"entities\":\"minecraft:villager\"," + fields + "}").getAsJsonObject());
    }

    @Test
    void parsesNeed() {
        NeedDefinition need = parse("""
                "range":[0, 20], "start":15, "answers":"hunger",
                "drain":{"every_seconds":40, "amount":2},
                "bands":[{"id":"starving","below":1},{"id":"hungry","below":10},{"id":"fed"}]
                """);

        assertTrue(need.stored());
        assertEquals(15, need.start());
        assertEquals(0.05, need.drain().perSecond(), 1e-9);
        assertNull(need.refill());
        assertEquals("hunger", need.answers());
        assertEquals("starving", need.band(0).id());
        assertEquals("hungry", need.band(1).id());
        assertEquals("fed", need.band(10).id());
        assertEquals("fed", need.band(20).id());
        assertEquals(20, need.clamp(35));
    }

    @Test
    void typesAndTags() {
        NeedDefinition need = NeedDefinition.parse(ID, JsonParser.parseString("""
                {"schema":"pheno:need/v1","entities":["minecraft:villager","#test:people"]}
                """).getAsJsonObject());

        assertFalse(need.entities().get(0).tag());
        assertTrue(need.entities().get(1).tag());
        assertEquals("test:people", need.entities().get(1).id().toString());
        assertEquals(100, need.start());
        assertNull(need.band(50));
    }

    @Test
    void valueExcludesStoredFields() {
        assertFalse(parse("\"value\":12").stored());
        for (String field : new String[]{"\"start\":5", "\"drain\":{}", "\"refill\":{}"}) {
            assertThrows(IllegalArgumentException.class, () -> parse("\"value\":12," + field));
        }
    }

    @Test
    void rejectsInvalid() {
        for (String fields : new String[]{
                "\"range\":[5, 5]",
                "\"start\":101",
                "\"drain\":{\"every_seconds\":0}",
                "\"value\":{\"type\":\"test:missing\"}",
                "\"condition\":{\"type\":\"test:missing\"}",
                "\"bands\":[{\"id\":\"a\",\"below\":20},{\"id\":\"b\",\"below\":10},{\"id\":\"c\"}]",
                "\"bands\":[{\"id\":\"a\",\"below\":20},{\"id\":\"a\"}]",
                "\"bands\":[{\"id\":\"a\"},{\"id\":\"b\"}]",
                "\"bands\":[{\"id\":\"a\",\"below\":20}]"}) {
            assertThrows(IllegalArgumentException.class, () -> parse(fields), fields);
        }
        assertThrows(IllegalArgumentException.class, () -> NeedDefinition.parse(ID,
                JsonParser.parseString("{\"schema\":\"pheno:need/v1\"}").getAsJsonObject()));
    }

    @Test
    void languageKeys() {
        Need need = new Need(ID, 5, 0, 20, "hungry");
        assertEquals("need.test.hunger", need.nameKey());
        assertEquals("need.test.hunger.hungry", need.bandKey());
        assertEquals(0.25, need.fraction(), 1e-9);
    }
}
