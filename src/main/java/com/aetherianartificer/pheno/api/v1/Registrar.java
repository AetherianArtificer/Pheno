package com.aetherianartificer.pheno.api.v1;

import com.aetherianartificer.pheno.api.v1.result.RegistrationResult;

/**
 * Where an extension adds its kinds. Each key is {@code namespace:path}, and data names it as {@code "type"}. A key that
 * is malformed, already taken, or in a namespace the mod may not use is refused: the result says why, the refusal is
 * logged, and nothing is thrown. Open only during {@link PhenoExtension#register}.
 */
public interface Registrar {

    RegistrationResult action(String key, JsonParser<Action> parser);

    RegistrationResult condition(String key, JsonParser<Condition> parser);

    RegistrationResult value(String key, JsonParser<Value> parser);

    RegistrationResult blockAction(String key, JsonParser<BlockAction> parser);

    /** Data may also name it by its path alone, as older block conditions are; the full key is preferred. */
    RegistrationResult blockCondition(String key, JsonParser<BlockCondition> parser);

    RegistrationResult itemAction(String key, JsonParser<ItemAction> parser);

    /** Data may also name it by its path alone, as older item conditions are; the full key is preferred. */
    RegistrationResult itemCondition(String key, JsonParser<ItemCondition> parser);

    RegistrationResult biEntityCondition(String key, JsonParser<BiEntityCondition> parser);

    /**
     * A kind of power. The component can be any object the mod defines, and the mod reads its own back with
     * {@link Powers#components}. What the component does is up to the mod.
     */
    RegistrationResult power(String key, JsonParser<Object> parser);

    /** Adds powers an entity has for the mod's own reasons (an illness stage, a worn item). */
    RegistrationResult powerSource(PowerSource source);
}
