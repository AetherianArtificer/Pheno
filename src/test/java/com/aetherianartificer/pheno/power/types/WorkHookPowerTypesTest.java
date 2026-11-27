package com.aetherianartificer.pheno.power.types;

import com.aetherianartificer.pheno.action.ActionTypes;
import com.aetherianartificer.pheno.action.block.types.AccelerateBlockActionType;
import com.aetherianartificer.pheno.action.types.ChangeResourceActionType;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkHookPowerTypesTest {

    @BeforeAll static void registerAction() {
        // accelerate holds a block tag; Townstead's suite only passed on 1.20.1 because another test bootstrapped first.
        com.aetherianartificer.pheno.TestBootstrap.ensure();
        ActionTypes.register(new ChangeResourceActionType());
    }

    private static JsonObject json(String raw) {
        return JsonParser.parseString(raw).getAsJsonObject();
    }

    @Test void whenWorkKeepsItsVerbFilter() {
        var parsed = (TriggerPowerType.Instance) new TriggerPowerType().parse(json("""
                {"type":"pheno:trigger","trigger":"when_work","verbs":["townstead:harvested","townstead:tilled"],
                 "action":{"type":"pheno:change_resource","resource":"test:grit","amount":1}}
                """));
        assertNotNull(parsed);
        assertEquals(TriggerPowerType.Trigger.WHEN_WORK, parsed.trigger());
        assertEquals(List.of("townstead:harvested", "townstead:tilled"), parsed.verbs());
        assertTrue(parsed.acceptsVerb("townstead:tilled"));
        assertFalse(parsed.acceptsVerb("townstead:fished"));
    }

    @Test void whenWorkWithoutVerbsAcceptsAll() {
        var single = (TriggerPowerType.Instance) new TriggerPowerType().parse(json("""
                {"type":"pheno:trigger","trigger":"work","verbs":"townstead:fished",
                 "action":{"type":"pheno:change_resource","resource":"test:grit","amount":1}}
                """));
        assertNotNull(single);
        assertTrue(single.acceptsVerb("townstead:fished"));
        var open = (TriggerPowerType.Instance) new TriggerPowerType().parse(json("""
                {"type":"pheno:trigger","trigger":"when_work",
                 "action":{"type":"pheno:change_resource","resource":"test:grit","amount":1}}
                """));
        assertTrue(open.acceptsVerb("anything"));
    }

    @Test void whenWorkAcceptsAnOutputFilter() {
        var parsed = (TriggerPowerType.Instance) new TriggerPowerType().parse(json("""
                {"type":"pheno:trigger","trigger":"when_work",
                 "item_condition":{"type":"pheno:constant","value":true},
                 "action":{"type":"pheno:change_resource","resource":"test:grit","amount":1}}
                """));
        assertNotNull(parsed);
        assertNotNull(parsed.itemCondition());
    }

    @Test void workModifierTargetsParse() {
        for (String target : List.of("durability_loss", "fishing_lure", "fishing_luck", "anvil_break_chance",
                "anvil_material_repair", "anvil_prior_work", "farmland_trample")) {
            var parsed = (ModifierPowerType.Instance) new ModifierPowerType().parse(json(
                    "{\"target\":\"" + target + "\",\"operation\":\"multiply\",\"value\":0.5}"));
            assertNotNull(parsed, target);
            assertNull(parsed.itemCondition(), target);
            assertNull(parsed.aura(), target);
        }
    }

    @Test void itemScopedModifierNeverAppliesWithoutAnItem() {
        var scoped = (ModifierPowerType.Instance) new ModifierPowerType().parse(json("""
                {"target":"durability_loss","operation":"multiply","value":0,
                 "item_condition":{"type":"pheno:constant","value":true}}
                """));
        assertNotNull(scoped);
        assertFalse(scoped.appliesToItem(null, null));
        var open = (ModifierPowerType.Instance) new ModifierPowerType().parse(json(
                "{\"target\":\"durability_loss\",\"value\":0}"));
        assertTrue(open.appliesToItem(null, null));
    }

    @Test void malformedItemFilterFailsClosed() {
        assertNull(new ModifierPowerType().parse(json("""
                {"target":"durability_loss","value":0,"item_condition":{"type":"unknown"}}
                """)));
    }

    @Test void auraParsesWithDefaultsAndACap() {
        var aura = (ModifierPowerType.Instance) new ModifierPowerType().parse(json("""
                {"target":"farmland_trample","operation":"set","value":0,"applies_to":{"radius":40,"self":false}}
                """));
        assertNotNull(aura.aura());
        assertEquals(ModifierPowerType.Aura.MAX_RADIUS, aura.aura().radius());
        assertFalse(aura.aura().includeSelf());
        var defaults = (ModifierPowerType.Instance) new ModifierPowerType().parse(json(
                "{\"target\":\"farmland_trample\",\"value\":0,\"applies_to\":{}}"));
        assertEquals(8, defaults.aura().radius());
        assertTrue(defaults.aura().includeSelf());
    }

    @Test void workBlockConditionsParseAndFailClosed() {
        var conditions = com.aetherianartificer.pheno.condition.block.BlockConditions.class;
        assertNotNull(com.aetherianartificer.pheno.condition.block.BlockConditions.parse(
                json("{\"type\":\"pheno:mature\"}")));
        assertNotNull(com.aetherianartificer.pheno.condition.block.BlockConditions.parse(
                json("{\"type\":\"pheno:farmland\"}")));
        // work_station belongs to a professions host: unknown until one registers it.
        assertNull(com.aetherianartificer.pheno.condition.block.BlockConditions.parse(
                json("{\"type\":\"pheno:work_station\",\"profession\":\"test:cook\"}")), "no host, no station kind");
        com.aetherianartificer.pheno.condition.block.BlockConditions.register("work_station",
                j -> j.has("profession") ? (level, pos) -> false : null);
        assertNotNull(com.aetherianartificer.pheno.condition.block.BlockConditions.parse(
                json("{\"type\":\"pheno:work_station\",\"profession\":\"test:cook\"}")));
        assertNull(com.aetherianartificer.pheno.condition.block.BlockConditions.parse(
                json("{\"type\":\"pheno:work_station\"}")), "a station needs its profession");
        assertNull(com.aetherianartificer.pheno.condition.block.BlockConditions.parse(
                json("{\"type\":\"pheno:in_work_area\",\"area\":\"test:unknown\"}")), "unknown area fails closed");
        assertNotNull(conditions);
    }

    @Test void destroyCanCollect() {
        assertNotNull(new com.aetherianartificer.pheno.action.block.types.DestroyBlockActionType()
                .parse(json("{\"collect\":true}")));
    }

    @Test void accelerateParses() {
        assertNotNull(new AccelerateBlockActionType().parse(json("{\"ticks\":5}")));
        assertNotNull(new AccelerateBlockActionType().parse(json("{}")));
    }
}
