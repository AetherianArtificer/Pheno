package com.aetherianartificer.pheno.api.impl.v1;

import com.aetherianartificer.pheno.PhenoHooks;
import com.aetherianartificer.pheno.api.v1.Action;
import com.aetherianartificer.pheno.api.v1.BiEntityCondition;
import com.aetherianartificer.pheno.api.v1.BlockAction;
import com.aetherianartificer.pheno.api.v1.BlockCondition;
import com.aetherianartificer.pheno.api.v1.Condition;
import com.aetherianartificer.pheno.api.v1.Hooks;
import com.aetherianartificer.pheno.api.v1.ItemAction;
import com.aetherianartificer.pheno.api.v1.ItemCondition;
import com.aetherianartificer.pheno.api.v1.Needs;
import com.aetherianartificer.pheno.api.v1.Nodes;
import com.aetherianartificer.pheno.api.v1.PhenoApiV1;
import com.aetherianartificer.pheno.api.v1.Powers;
import com.aetherianartificer.pheno.api.v1.Value;
import com.aetherianartificer.pheno.power.Power;
import com.google.gson.JsonElement;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Pheno's implementation of {@link PhenoApiV1}, found by name through {@link PhenoApiV1#IMPLEMENTATION}. */
public final class PhenoApiV1Impl implements PhenoApiV1 {

    static final int REVISION = 3;

    @Override public java.util.Optional<com.aetherianartificer.pheno.api.v1.PackReports> packReports() {
        return java.util.Optional.of(ReloadReports.INSTANCE);
    }

    private final Nodes nodes = new NodesImpl();
    private final Powers powers = new PowersImpl();
    private final Hooks hooks = new HooksImpl();
    private final Needs needs = new NeedsImpl();

    @Override public int getApiVersion() { return 1; }
    @Override public int getApiRevision() { return REVISION; }

    @Override
    public String getModVersion() {
        //? if neoforge {
        return net.neoforged.fml.ModList.get().getModContainerById(com.aetherianartificer.pheno.Pheno.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("unknown");
        //?} else {
        /*return net.minecraftforge.fml.ModList.get().getModContainerById(com.aetherianartificer.pheno.Pheno.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("unknown");
        *///?}
    }

    @Override
    public com.aetherianartificer.pheno.api.v1.result.RegistrationResult register(com.aetherianartificer.pheno.api.v1.PhenoExtension extension) {
        return Extensions.register(extension);
    }

    @Override public Nodes nodes() { return nodes; }
    @Override public Powers powers() { return powers; }
    @Override public Hooks hooks() { return hooks; }
    @Override public Optional<Needs> needs() { return Optional.of(needs); }

    private static final class NodesImpl implements Nodes {
        @Override
        public Action action(JsonElement json) {
            return Adapters.action(com.aetherianartificer.pheno.action.Actions.parse(json));
        }

        @Override
        public Condition condition(JsonElement json) {
            return Adapters.condition(com.aetherianartificer.pheno.condition.Conditions.parse(json));
        }

        @Override
        public Value value(JsonElement json) {
            return Adapters.value(com.aetherianartificer.pheno.value.Values.parse(json));
        }

        @Override
        public BlockAction blockAction(JsonElement json) {
            return Adapters.blockAction(com.aetherianartificer.pheno.action.block.BlockActions.parse(json));
        }

        @Override
        public BlockCondition blockCondition(JsonElement json) {
            var node = com.aetherianartificer.pheno.condition.block.BlockConditions.parse(json);
            return node == null ? null : node::test;
        }

        @Override
        public ItemCondition itemCondition(JsonElement json) {
            var node = com.aetherianartificer.pheno.condition.item.ItemConditions.parse(json);
            return node == null ? null : node::test;
        }

        @Override
        public ItemAction itemAction(JsonElement json) {
            return Adapters.itemAction(com.aetherianartificer.pheno.action.item.ItemActions.parse(json));
        }

        @Override
        public BiEntityCondition biEntityCondition(JsonElement json) {
            var node = com.aetherianartificer.pheno.condition.bientity.BiEntityConditions.parse(json);
            return node == null ? null : node::test;
        }

        @Override
        public boolean run(Action action, LivingEntity entity, LivingEntity other) {
            return run(action, entity, other, entity);
        }

        @Override
        public boolean run(Action action, LivingEntity entity, LivingEntity other, LivingEntity origin) {
            if (action == null || entity == null || entity.level().isClientSide()) return false;
            var ctx = new com.aetherianartificer.pheno.action.ActionContext(entity, other, origin == null ? entity : origin);
            action.run(new Views.Action(ctx));
            return ctx.succeeded();
        }

        @Override
        public boolean test(Condition condition, LivingEntity entity) {
            return test(condition, entity, null);
        }

        @Override
        public boolean test(Condition condition, LivingEntity entity, LivingEntity other) {
            if (condition == null || entity == null) return false;
            return condition.test(new Views.Condition(new com.aetherianartificer.pheno.condition.ConditionContext(entity, other, entity)));
        }

        @Override
        public LivingEntity actorBehind(net.minecraft.world.entity.player.Player player) {
            return com.aetherianartificer.pheno.action.block.StandIns.actorFor(player);
        }
    }

    private static final class PowersImpl implements Powers {
        @Override
        public <T> List<T> components(LivingEntity entity, Class<T> type) {
            if (entity == null || type == null) return List.of();
            List<T> out = new ArrayList<>();
            for (Power power : com.aetherianartificer.pheno.power.Powers.active(entity)) {
                Object component = power.component() instanceof Adapters.Component made ? made.value() : power.component();
                if (type.isInstance(component)) out.add(type.cast(component));
            }
            return out;
        }

        @Override
        public boolean has(LivingEntity entity, ResourceLocation id) {
            if (entity == null || id == null) return false;
            for (Power power : com.aetherianartificer.pheno.power.Powers.active(entity)) {
                if (id.equals(power.id())) return true;
            }
            return false;
        }

        @Override
        public void invalidate(LivingEntity entity) {
            if (entity != null) com.aetherianartificer.pheno.power.Powers.invalidate(entity);
        }

        @Override
        public void fire(LivingEntity bearer, ResourceLocation event, LivingEntity other, BlockPos pos, ItemStack item, float amount) {
            if (bearer == null || event == null) return;
            com.aetherianartificer.pheno.trigger.PowerTriggers.onEvent(bearer, event.toString(), other, pos, item, amount);
        }

        @Override
        public float modify(LivingEntity entity, ResourceLocation mechanic, float base) {
            if (entity == null || mechanic == null) return base;
            return com.aetherianartificer.pheno.hook.PowerHooks.custom(entity, mechanic, base);
        }

        @Override
        public float modify(LivingEntity entity, ResourceLocation mechanic, float base, ItemStack subject) {
            if (entity == null || mechanic == null) return base;
            return com.aetherianartificer.pheno.hook.PowerHooks.custom(entity, mechanic, base, subject);
        }

        @Override
        public Object parse(com.google.gson.JsonObject definition) {
            return definition == null ? null : com.aetherianartificer.pheno.power.PowerTypes.parse(definition);
        }

        @Override
        public void revoke(LivingEntity entity, ResourceLocation id, Object parsed) {
            if (entity == null || id == null || !(parsed instanceof com.aetherianartificer.pheno.power.PowerComponent component)
                    || entity.level().isClientSide()) return;
            com.aetherianartificer.pheno.attribute.AttributeApplier.removeFor(entity, List.of(new Power(id, component)));
        }

        @Override
        public String group(LivingEntity entity) {
            if (entity == null) return "DEFAULT";
            return com.aetherianartificer.pheno.power.EntityGroups.of(entity).name();
        }
    }

    private static final class NeedsImpl implements Needs {
        private static Need view(com.aetherianartificer.pheno.need.Needs.Reading need) {
            return new Need(need.id(), need.value(), need.min(), need.max(), need.band());
        }

        @Override
        public List<Need> of(LivingEntity entity) {
            if (entity == null) return List.of();
            return com.aetherianartificer.pheno.need.Needs.of(entity).stream().map(NeedsImpl::view).toList();
        }

        @Override
        public Optional<Need> get(LivingEntity entity, ResourceLocation id) {
            return Optional.ofNullable(com.aetherianartificer.pheno.need.Needs.get(entity, id)).map(NeedsImpl::view);
        }

        @Override
        public boolean set(LivingEntity entity, ResourceLocation id, double value) {
            return entity != null && id != null && com.aetherianartificer.pheno.need.Needs.set(entity, id, value);
        }

        @Override
        public boolean change(LivingEntity entity, ResourceLocation id, double delta) {
            return entity != null && id != null && com.aetherianartificer.pheno.need.Needs.change(entity, id, delta);
        }

        @Override
        public void suppress(BiPredicate<LivingEntity, ResourceLocation> test) {
            com.aetherianartificer.pheno.need.Needs.suppress(test);
        }

        @Override
        public void onBandChange(BandListener listener) {
            if (listener != null) com.aetherianartificer.pheno.need.Needs.onBandChange(listener::changed);
        }
    }

    private static final class HooksImpl implements Hooks {
        @Override
        public void flag(String key, Predicate<LivingEntity> test) {
            if (key != null && test != null) PhenoHooks.registerFlag(key, test);
        }

        @Override
        public void reading(String key, ToDoubleFunction<LivingEntity> reading) {
            if (key != null && reading != null) PhenoHooks.registerReading(key, reading);
        }

        @Override
        public void carrier(Predicate<LivingEntity> test) {
            if (test != null) PhenoHooks.addCarrier(test);
        }

        @Override
        public void partLost(BiPredicate<LivingEntity, String> test) {
            PhenoHooks.addPartLost(test);
        }
    }
}
