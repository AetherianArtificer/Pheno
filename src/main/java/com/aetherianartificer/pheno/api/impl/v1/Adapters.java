package com.aetherianartificer.pheno.api.impl.v1;

import com.aetherianartificer.pheno.power.PowerComponent;

/**
 * Turns API nodes into Pheno's own (for registering an extension's kinds) and Pheno's into API nodes (for
 * {@link com.aetherianartificer.pheno.api.v1.Nodes}). Each crossing costs a view and a call; a throw from extension code
 * is logged once and the node does nothing.
 */
final class Adapters {

    private Adapters() {}

    // API to internal, for registered kinds.

    static com.aetherianartificer.pheno.action.Action action(String key, com.aetherianartificer.pheno.api.v1.Action node) {
        return ctx -> {
            try {
                node.run(new Views.Action(ctx));
            } catch (RuntimeException e) {
                Guard.ran(key, e);
                ctx.fail();
            }
        };
    }

    static com.aetherianartificer.pheno.condition.Condition condition(String key, com.aetherianartificer.pheno.api.v1.Condition node) {
        boolean subjects = node.supportsSubject();
        return new com.aetherianartificer.pheno.condition.Condition() {
            @Override
            public boolean test(com.aetherianartificer.pheno.condition.ConditionContext ctx) {
                if (ctx.subject() != null && !subjects) return false;
                try {
                    return node.test(new Views.Condition(ctx));
                } catch (RuntimeException e) {
                    Guard.ran(key, e);
                    return false;
                }
            }

            @Override
            public boolean supportsSubject() {
                return subjects;
            }
        };
    }

    static com.aetherianartificer.pheno.value.Value value(String key, com.aetherianartificer.pheno.api.v1.Value node) {
        return ctx -> {
            if (ctx.subject() != null) return 0;
            try {
                return node.get(new Views.Value(ctx));
            } catch (RuntimeException e) {
                Guard.ran(key, e);
                return 0;
            }
        };
    }

    static com.aetherianartificer.pheno.action.block.BlockAction blockAction(String key, com.aetherianartificer.pheno.api.v1.BlockAction node) {
        return ctx -> {
            try {
                node.run(new Views.Block(ctx));
            } catch (RuntimeException e) {
                Guard.ran(key, e);
                ctx.fail();
            }
        };
    }

    static com.aetherianartificer.pheno.condition.block.BlockCondition blockCondition(String key, com.aetherianartificer.pheno.api.v1.BlockCondition node) {
        return (level, pos) -> {
            try {
                return node.test(level, pos);
            } catch (RuntimeException e) {
                Guard.ran(key, e);
                return false;
            }
        };
    }

    static com.aetherianartificer.pheno.condition.item.ItemCondition itemCondition(String key, com.aetherianartificer.pheno.api.v1.ItemCondition node) {
        return (level, stack) -> {
            try {
                return node.test(level, stack);
            } catch (RuntimeException e) {
                Guard.ran(key, e);
                return false;
            }
        };
    }

    static com.aetherianartificer.pheno.action.item.ItemAction itemAction(String key, com.aetherianartificer.pheno.api.v1.ItemAction node) {
        return ctx -> {
            try {
                node.run(new Views.Item(ctx));
            } catch (RuntimeException e) {
                Guard.ran(key, e);
            }
        };
    }

    static com.aetherianartificer.pheno.condition.bientity.BiEntityCondition biEntityCondition(String key, com.aetherianartificer.pheno.api.v1.BiEntityCondition node) {
        return (actor, target) -> {
            try {
                return node.test(actor, target);
            } catch (RuntimeException e) {
                Guard.ran(key, e);
                return false;
            }
        };
    }

    /** A power component that is any object an extension made. */
    record Component(String typeKey, Object value) implements PowerComponent {}

    static PowerComponent component(String key, Object made) {
        return made instanceof PowerComponent own ? own : new Component(key, made);
    }

    // Internal to API, for Nodes.

    static com.aetherianartificer.pheno.api.v1.Action action(com.aetherianartificer.pheno.action.Action node) {
        if (node == null) return null;
        return ctx -> {
            var inner = Views.unwrap(ctx);
            node.run(inner);
            if (!(ctx instanceof Views.Action) && !inner.succeeded()) ctx.fail();
        };
    }

    static com.aetherianartificer.pheno.api.v1.Condition condition(com.aetherianartificer.pheno.condition.Condition node) {
        if (node == null) return null;
        com.aetherianartificer.pheno.api.v1.Condition out = ctx -> {
            var inner = Views.unwrap(ctx);
            return inner != null && node.test(inner);
        };
        return node.supportsSubject() ? com.aetherianartificer.pheno.api.v1.Condition.subjectAware(out) : out;
    }

    static com.aetherianartificer.pheno.api.v1.Value value(com.aetherianartificer.pheno.value.Value node) {
        if (node == null) return null;
        return ctx -> {
            var inner = Views.unwrap(ctx);
            return inner == null ? 0 : node.get(inner);
        };
    }

    static com.aetherianartificer.pheno.api.v1.BlockAction blockAction(com.aetherianartificer.pheno.action.block.BlockAction node) {
        if (node == null) return null;
        return ctx -> {
            var inner = Views.unwrap(ctx);
            if (node.canRun(inner)) node.run(inner);
            else inner.fail();
            if (!(ctx instanceof Views.Block) && !inner.succeeded()) ctx.fail();
        };
    }

    static com.aetherianartificer.pheno.api.v1.ItemAction itemAction(com.aetherianartificer.pheno.action.item.ItemAction node) {
        if (node == null) return null;
        return ctx -> node.run(Views.unwrap(ctx));
    }
}
