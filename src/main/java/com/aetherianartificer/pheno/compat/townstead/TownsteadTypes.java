package com.aetherianartificer.pheno.compat.townstead;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionContext;
import com.aetherianartificer.pheno.action.ActionType;
import com.aetherianartificer.pheno.condition.Condition;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.condition.ConditionType;
import com.aetherianartificer.pheno.selector.SelectorContext;
import com.aetherianartificer.pheno.value.Value;
import com.aetherianartificer.pheno.value.ValueType;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * While Townstead is installed, the types whose answer lives in Townstead's systems (life stages,
 * climate zones, villager body heat and fatigue, villager pets) run Townstead's own copy of the type,
 * found by key in Townstead's registries. Pheno's own type answers when Townstead's copy lacks the
 * key, rejects the JSON, or the context has no entity to hand over (a subject being asked about).
 * Nothing here compiles against Townstead.
 */
public final class TownsteadTypes {

    private static final String BASE = "com.aetherianartificer.townstead.pheno.";

    private static volatile boolean probed;
    private static boolean ready;
    private static Method conditionTypes, actionTypes, valueTypes;
    private static Method conditionParse, conditionTest, conditionAt;
    private static Method actionParse, actionRun, actionFocus, actionSucceeded;
    private static Method valueParse, valueGet, selectorOfBlock;
    private static Constructor<?> conditionContext, actionContext;

    private TownsteadTypes() {}

    public static ConditionType wrap(ConditionType own) {
        if (!Pheno.townsteadPresent() || !probe()) return own;
        return new ConditionType() {
            @Override public String key() { return own.key(); }

            @Override public Condition parse(JsonObject json) {
                Condition mine = own.parse(json);
                Object theirs = townsteadNode(conditionTypes, conditionParse, own.key(), json);
                if (theirs == null) return mine;
                boolean subject = mine != null && mine.supportsSubject();
                return new Condition() {
                    @Override public boolean test(ConditionContext ctx) {
                        LivingEntity entity = ctx.entity();
                        if (ctx.subject() == null && entity != null) {
                            try {
                                Object tc = conditionContext.newInstance(entity, ctx.other(), ctx.origin());
                                BlockPos pos = ctx.pos();
                                if (pos != null && !pos.equals(entity.blockPosition())) tc = conditionAt.invoke(tc, pos);
                                return Boolean.TRUE.equals(conditionTest.invoke(theirs, tc));
                            } catch (ReflectiveOperationException | RuntimeException e) {
                                // fall back to Pheno's own answer
                            }
                        }
                        return mine != null && mine.test(ctx);
                    }

                    @Override public boolean supportsSubject() { return subject; }
                };
            }
        };
    }

    public static ActionType wrap(ActionType own) {
        if (!Pheno.townsteadPresent() || !probe()) return own;
        return new ActionType() {
            @Override public String key() { return own.key(); }

            @Override public Action parse(JsonObject json) {
                Action mine = own.parse(json);
                Object theirs = townsteadNode(actionTypes, actionParse, own.key(), json);
                if (theirs == null) return mine;
                return ctx -> {
                    LivingEntity entity = ctx.entity();
                    if (entity != null) {
                        try {
                            LivingEntity origin = ctx.origin() == null ? entity : ctx.origin();
                            Object tc = actionContext.newInstance(entity, ctx.other(), origin);
                            if (ctx.focusBlock() != null) tc = actionFocus.invoke(tc, ctx.focusBlock());
                            actionRun.invoke(theirs, tc);
                            if (!Boolean.TRUE.equals(actionSucceeded.invoke(tc))) ctx.fail();
                            return;
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            // fall back to Pheno's own action
                        }
                    }
                    if (mine != null) mine.run(ctx);
                };
            }
        };
    }

    public static ValueType wrap(ValueType own) {
        if (!Pheno.townsteadPresent() || !probe()) return own;
        return new ValueType() {
            @Override public String key() { return own.key(); }

            @Override public Value parse(JsonObject json) {
                Value mine = own.parse(json);
                Object theirs = townsteadNode(valueTypes, valueParse, own.key(), json);
                if (theirs == null) return mine;
                return ctx -> {
                    Level level = ctx.level();
                    if (level != null) {
                        try {
                            Object tc = selectorOfBlock.invoke(null, level, ctx.focusBlock(), ctx.self());
                            return ((Number) valueGet.invoke(theirs, tc)).doubleValue();
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            // fall back to Pheno's own reading
                        }
                    }
                    return mine == null ? 0 : mine.get(ctx);
                };
            }
        };
    }

    /** Townstead's parsed node for this key, or null when its copy lacks the key or rejects the JSON. */
    private static @Nullable Object townsteadNode(Method registryGet, Method typeParse, String key, JsonObject json) {
        try {
            Optional<?> type = (Optional<?>) registryGet.invoke(null, key);
            return type.isPresent() ? typeParse.invoke(type.get(), json.deepCopy()) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** A registry's own-only lookup; a Townstead from before the bridge has only {@code get}, which is own-only there. */
    private static Method ownLookup(Class<?> registry) throws NoSuchMethodException {
        try {
            return registry.getMethod("own", String.class);
        } catch (NoSuchMethodException e) {
            return registry.getMethod("get", String.class);
        }
    }

    private static synchronized boolean probe() {
        if (probed) return ready;
        probed = true;
        try {
            Class<?> condition = Class.forName(BASE + "condition.Condition");
            Class<?> conditionType = Class.forName(BASE + "condition.ConditionType");
            Class<?> conditionCtx = Class.forName(BASE + "condition.ConditionContext");
            Class<?> action = Class.forName(BASE + "action.Action");
            Class<?> actionType = Class.forName(BASE + "action.ActionType");
            Class<?> actionCtx = Class.forName(BASE + "action.ActionContext");
            Class<?> value = Class.forName(BASE + "value.Value");
            Class<?> valueType = Class.forName(BASE + "value.ValueType");
            Class<?> selectorCtx = Class.forName(BASE + "selector.SelectorContext");
            // Townstead's own registry only: its full lookup falls back to Pheno, which would come back here.
            conditionTypes = ownLookup(Class.forName(BASE + "condition.ConditionTypes"));
            actionTypes = ownLookup(Class.forName(BASE + "action.ActionTypes"));
            valueTypes = ownLookup(Class.forName(BASE + "value.ValueTypes"));
            conditionParse = conditionType.getMethod("parse", JsonObject.class);
            conditionTest = condition.getMethod("test", conditionCtx);
            conditionAt = conditionCtx.getMethod("at", BlockPos.class);
            conditionContext = conditionCtx.getConstructor(LivingEntity.class, LivingEntity.class, LivingEntity.class);
            actionParse = actionType.getMethod("parse", JsonObject.class);
            actionRun = action.getMethod("run", actionCtx);
            actionFocus = actionCtx.getMethod("withFocusBlock", BlockPos.class);
            actionSucceeded = actionCtx.getMethod("succeeded");
            actionContext = actionCtx.getConstructor(LivingEntity.class, LivingEntity.class, LivingEntity.class);
            valueParse = valueType.getMethod("parse", JsonObject.class);
            valueGet = value.getMethod("get", selectorCtx);
            selectorOfBlock = selectorCtx.getMethod("ofBlock", Level.class, BlockPos.class, LivingEntity.class);
            ready = true;
            Pheno.LOGGER.info("[pheno] Townstead is installed; life stage, climate, body heat, energy and pet types use its systems");
        } catch (ReflectiveOperationException | LinkageError e) {
            Pheno.LOGGER.warn("[pheno] Townstead's Pheno types not found ({}); Pheno's own answer them", e.toString());
            ready = false;
        }
        return ready;
    }
}
