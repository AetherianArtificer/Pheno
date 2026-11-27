package com.aetherianartificer.pheno.api;

import com.aetherianartificer.pheno.api.impl.v1.Extensions;
import com.aetherianartificer.pheno.api.v1.PhenoApiV1;
import com.aetherianartificer.pheno.api.v1.PhenoExtension;
import com.aetherianartificer.pheno.api.v1.Registrar;
import com.aetherianartificer.pheno.condition.ConditionTypes;
import com.aetherianartificer.pheno.condition.block.BlockConditions;
import com.aetherianartificer.pheno.condition.item.ItemConditions;
import com.aetherianartificer.pheno.value.ValueTypes;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.aetherianartificer.pheno.api.v1.result.RegistrationResult;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An extension registered through the API reaches Pheno's own parsers, and the registrar's rules hold. */
class ExtensionRegistrationTest {

    static final AtomicInteger PARSED = new AtomicInteger();
    /** What the registrar answered for each refusal, by the status it gave. */
    static final Map<RegistrationResult.Status, String> REFUSED = new EnumMap<>(RegistrationResult.Status.class);
    static RegistrationResult handedOver;
    static RegistrationResult first;

    /** Handed over the way a mod does from its common setup. */
    public static final class Sample implements PhenoExtension {
        @Override public String modId() { return "apitest"; }

        @Override
        public void register(Registrar r) {
            first = r.condition("apitest:always", json -> ctx -> true);
            r.value("apitest:seven", json -> ctx -> 7);
            r.blockCondition("apitest:never", json -> {
                PARSED.incrementAndGet();
                return (level, pos) -> false;
            });
            r.itemCondition("apitest:empty", json -> (level, stack) -> stack.isEmpty());
            r.condition("apitest:broken", json -> { throw new IllegalStateException("bad parser"); });
            // Refused: Pheno's namespace, no namespace, upper case, and a key already taken.
            for (RegistrationResult refused : new RegistrationResult[] {
                    r.condition("pheno:sneaky", json -> ctx -> true),
                    r.condition("unnamespaced", json -> ctx -> true),
                    r.condition("apitest:Upper", json -> ctx -> true),
                    r.condition("apitest:always", json -> ctx -> false)}) {
                REFUSED.put(refused.status(), refused.key());
            }
        }
    }

    @BeforeAll
    static void register() {
        com.aetherianartificer.pheno.TestBootstrap.ensure();
        // Handed over before Pheno's own kinds are in, it waits for them.
        handedOver = PhenoApiV1.get().register(new Sample());
        Extensions.builtinsReady();
    }

    @Test
    void anEarlyExtensionWaitsForPhenoAndThenRuns() {
        assertEquals(RegistrationResult.Status.QUEUED, handedOver.status());
        assertEquals("apitest", handedOver.key());
        assertTrue(first.applied());
        assertTrue(ConditionTypes.own("apitest:always").isPresent());
        assertTrue(ValueTypes.own("apitest:seven").isPresent());
    }

    @Test
    void refusedKeysAreNotRegistered() {
        assertEquals("pheno:sneaky", REFUSED.get(RegistrationResult.Status.RESERVED_NAMESPACE));
        assertEquals("apitest:always", REFUSED.get(RegistrationResult.Status.TAKEN));
        assertNotNull(REFUSED.get(RegistrationResult.Status.INVALID_KEY));
        assertFalse(ConditionTypes.own("pheno:sneaky").isPresent());
        assertFalse(ConditionTypes.own("unnamespaced").isPresent());
        assertFalse(ConditionTypes.own("apitest:upper").isPresent());
        assertFalse(ConditionTypes.own("apitest:Upper").isPresent());
    }

    @Test
    void theFirstRegistrationOfAKeyStays() {
        var condition = ConditionTypes.own("apitest:always").orElseThrow()
                .parse(JsonParser.parseString("{\"type\":\"apitest:always\"}").getAsJsonObject());
        assertNotNull(condition);
    }

    @Test
    void aThrowingParserDropsTheNode() {
        assertNull(com.aetherianartificer.pheno.condition.Conditions.parse(
                JsonParser.parseString("{\"type\":\"apitest:broken\"}")));
    }

    @Test
    void blockConditionsResolveByFullKeyAndByPath() {
        int before = PARSED.get();
        var full = BlockConditions.parse(JsonParser.parseString("{\"type\":\"apitest:never\"}"));
        assertNotNull(full);
        assertFalse(full.test(null, null));
        assertNotNull(BlockConditions.parse(JsonParser.parseString("{\"type\":\"never\"}")));
        assertEquals(before + 2, PARSED.get());
        // Block conditions have always ignored a namespace they don't know and matched by path; that stays, for old data.
        assertNull(BlockConditions.parse(JsonParser.parseString("{\"type\":\"othermod:nothing_here\"}")));
    }

    @Test
    void itemConditionsResolveByFullKey() {
        // Parse only: ItemStack cannot initialize in 1.20.1 unit tests, where the registries are empty.
        assertNotNull(ItemConditions.parse(JsonParser.parseString("{\"type\":\"apitest:empty\"}")));
        assertNull(ItemConditions.parse(JsonParser.parseString("{\"type\":\"apitest:missing\"}")));
    }

    @Test
    void nestedParsingFindsExtensionKinds() {
        var nodes = PhenoApiV1.get().nodes();
        assertNotNull(nodes.condition(JsonParser.parseString("{\"type\":\"apitest:always\"}")));
        assertNull(nodes.condition(JsonParser.parseString("{\"type\":\"apitest:missing\"}")));
        assertNull(nodes.condition(null));
        assertEquals(1, PhenoApiV1.get().getApiVersion());
    }
}
