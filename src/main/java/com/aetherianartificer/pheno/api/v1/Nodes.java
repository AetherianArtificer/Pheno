package com.aetherianartificer.pheno.api.v1;

import com.google.gson.JsonElement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Pheno's own parsers, for an extension's nested fields (a {@code "condition"}, an {@code "actions"} list) and for a
 * mod running Pheno data from its own code. Every parse returns null when the element is absent or invalid. Nodes
 * parse any registered kind, Pheno's own and other mods' alike.
 */
public interface Nodes {

    Action action(JsonElement json);

    Condition condition(JsonElement json);

    Value value(JsonElement json);

    BlockAction blockAction(JsonElement json);

    BlockCondition blockCondition(JsonElement json);

    ItemCondition itemCondition(JsonElement json);

    ItemAction itemAction(JsonElement json);

    BiEntityCondition biEntityCondition(JsonElement json);

    /**
     * Runs {@code action} as {@code entity}, against {@code other} (which may be null), on the server.
     * Returns whether it succeeded; false on a client or for a null action.
     */
    boolean run(Action action, LivingEntity entity, LivingEntity other);

    /**
     * As {@link #run(Action, LivingEntity, LivingEntity)}, with {@code origin} as the bearer the action is done for (a
     * caster whose skill lands on {@code entity}). A null origin is {@code entity}.
     */
    boolean run(Action action, LivingEntity entity, LivingEntity other, LivingEntity origin);

    /** Asks {@code condition} about {@code entity}. False for a null condition or entity. */
    boolean test(Condition condition, LivingEntity entity);

    /** Asks {@code condition} about {@code entity}, with {@code other} (which may be null) as the counterpart. */
    boolean test(Condition condition, LivingEntity entity, LivingEntity other);

    /**
     * The entity really at work when {@code player} uses something: Pheno's block actions use blocks for a villager
     * through a stand-in player, which has no skills and earns nothing. Null when {@code player} stands in for no one.
     */
    LivingEntity actorBehind(Player player);
}
