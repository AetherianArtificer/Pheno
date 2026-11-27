package com.aetherianartificer.pheno.climate;

import com.aetherianartificer.pheno.TestBootstrap;
import com.aetherianartificer.pheno.action.types.AdjustBodyTemperatureActionType;
import com.aetherianartificer.pheno.action.types.AdoptPetActionType;
import com.aetherianartificer.pheno.action.types.EnergizeActionType;
import com.aetherianartificer.pheno.action.types.PetRestActionType;
import com.aetherianartificer.pheno.condition.types.LifeStageConditionType;
import com.aetherianartificer.pheno.lifestage.LifeStage;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MovedHostTypesTest {

    @BeforeAll
    static void boot() {
        TestBootstrap.ensure();
    }

    private static JsonObject json(String raw) {
        return JsonParser.parseString(raw).getAsJsonObject();
    }

    @Test
    void biomeCelsiusFollowsTheAnchors() {
        assertEquals(-12f, Climates.biomeToCelsius(-0.5f), 1e-4);
        assertEquals(-3f, Climates.biomeToCelsius(0.15f), 1e-4);
        assertEquals(13f, Climates.biomeToCelsius(0.8f), 1e-4);
        assertEquals(26f, Climates.biomeToCelsius(2.0f), 1e-4);
        // plains (0.8) to desert (2.0) climbs between the anchors
        float savanna = Climates.biomeToCelsius(1.2f);
        assertTrue(savanna > 24f && savanna < 26f, "savanna " + savanna);
    }

    @Test
    void lifeStageParsesStagesAndTags() {
        LifeStageConditionType type = new LifeStageConditionType();
        assertNotNull(type.parse(json("{\"stage\": [\"child\", \"TEEN\"]}")));
        assertNotNull(type.parse(json("{\"tag\": \"examplepack:can_drink\"}")));
        assertNull(type.parse(json("{\"stage\": \"elder\"}")));
        assertNull(type.parse(json("{\"tag\": \"examplepack:x\", \"stage\": \"adult\"}")));
        assertTrue(type.parse(json("{\"stage\": \"adult\"}")).supportsSubject());
        assertEquals(LifeStage.SENIOR, LifeStage.parse(" senior "));
    }

    @Test
    void actionsParse() {
        assertNotNull(new AdjustBodyTemperatureActionType(AdjustBodyTemperatureActionType.WARM, true)
                .parse(json("{\"amount\": 2, \"duration\": 100}")));
        assertNotNull(new EnergizeActionType().parse(json("{\"amount\": 5}")));
        assertNotNull(new AdoptPetActionType().parse(json("{\"entity_type\": \"minecraft:wolf\"}")));
        assertNull(new AdoptPetActionType().parse(json("{}")));
        assertNotNull(new PetRestActionType().parse(json("{\"building\": [\"inn\", \"home\"], \"inside\": true}")));
    }
}
