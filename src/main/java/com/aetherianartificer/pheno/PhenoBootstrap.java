package com.aetherianartificer.pheno;

/** Registers Pheno's built-in condition, action, selector and value types. */
final class PhenoBootstrap {
    private PhenoBootstrap() {}

    static void registerAll() {
        registerConditionTypes();
        registerBiEntityConditionTypes();
        registerActionTypes();
        registerSelectorTypes();
        registerPowerTypes();
        registerEngineTypes();
        // Optional integrations: their classes load only when the mod they read is installed.
        if (com.aetherianartificer.pheno.data.Mods.isLoaded("mca")) {
            com.aetherianartificer.pheno.compat.mca.McaIntegration.register();
            Pheno.LOGGER.info("[pheno] MCA Reborn found: MCA conditions, villager carriers and body scale on");
        }
        // Townstead registers its own.
        if (!com.aetherianartificer.pheno.data.Mods.isLoaded("townstead")) {
            com.aetherianartificer.pheno.condition.ConditionTypes.register(
                    new com.aetherianartificer.pheno.habit.HabitDueConditionType());
            com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                    new com.aetherianartificer.pheno.habit.HabitDoneBlockActionType());
        }
    }

    static void registerConditionTypes() {
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ReservedConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.cosmetic.WearingCosmeticConditionType());
        com.aetherianartificer.pheno.condition.types.StateConditionType[] states = {
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:on_fire", ctx -> ctx.entity().isOnFire()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:daytime", ctx -> ctx.level().isDay()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:glowing", ctx -> ctx.entity().isCurrentlyGlowing()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:invisible", ctx -> ctx.entity().isInvisible()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:using_item", ctx -> ctx.entity().isUsingItem()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:riding", ctx -> ctx.entity().isPassenger()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:passenger", ctx -> !ctx.entity().getPassengers().isEmpty()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:tameable", ctx -> ctx.entity() instanceof net.minecraft.world.entity.animal.horse.AbstractHorse
                                || ctx.entity() instanceof net.minecraft.world.entity.TamableAnimal
                                || ctx.entity() instanceof net.minecraft.world.entity.OwnableEntity),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:tamed", ctx -> {
                            if (ctx.entity() instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse) {
                                return horse.isTamed();
                            }
                            if (ctx.entity() instanceof net.minecraft.world.entity.TamableAnimal animal) {
                                return animal.isTame();
                            }
                            return ctx.entity() instanceof net.minecraft.world.entity.OwnableEntity ownable
                                    && ownable.getOwnerUUID() != null;
                        }),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:alive", ctx -> ctx.entity().isAlive()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:baby", ctx -> ctx.entity() instanceof net.minecraft.world.entity.AgeableMob mob
                                && mob.isBaby()),
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:named", ctx -> ctx.entity().hasCustomName()),
        };
        for (var state : states) {
            com.aetherianartificer.pheno.condition.ConditionTypes.register(state);
        }
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ShearableConditionType());
        com.aetherianartificer.pheno.condition.types.NumericConditionType[] numerics = {
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:air_supply", ctx -> ctx.entity().getAirSupply()),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:fall_distance", ctx -> ctx.entity().fallDistance),
                // Players read their food data; other entities ask whichever mod gives them a hunger meter.
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:hunger", ctx -> ctx.entity() instanceof net.minecraft.world.entity.player.Player p
                                ? p.getFoodData().getFoodLevel() : PhenoHooks.reading("hunger", ctx.entity())),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:thirst", ctx -> com.aetherianartificer.pheno.compat.thirst.ThirstMods.thirst(ctx.entity())),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:energy", ctx -> PhenoHooks.reading("energy", ctx.entity())),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:saturation_level", ctx -> ctx.entity() instanceof net.minecraft.world.entity.player.Player p ? p.getFoodData().getSaturationLevel() : Double.NaN),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:xp_levels", ctx -> ctx.entity() instanceof net.minecraft.world.entity.player.Player p ? p.experienceLevel : Double.NaN),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:xp_points", ctx -> ctx.entity() instanceof net.minecraft.world.entity.player.Player p ? p.totalExperience : Double.NaN),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:max_health", ctx -> ctx.entity().getMaxHealth()),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:body_temperature", ctx -> PhenoHooks.reading("body_temperature", ctx.entity())),
                new com.aetherianartificer.pheno.condition.types.NumericConditionType(
                        "pheno:ambient_temperature", ctx -> ctx.level() instanceof net.minecraft.server.level.ServerLevel level
                                ? com.aetherianartificer.pheno.compat.temperature.TemperatureMods.ambientCelsius(level, ctx.pos())
                                : PhenoHooks.reading("ambient_temperature", ctx.entity())),
        };
        for (var numeric : numerics) {
            com.aetherianartificer.pheno.condition.ConditionTypes.register(numeric);
        }
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.BrightnessConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.AttackStrengthConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.WardedConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:summoned", ctx -> com.aetherianartificer.pheno.combat.Minions.isMinion(ctx.entity())));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:dashing", ctx -> com.aetherianartificer.pheno.combat.Dashes.isDashing(ctx.entity())));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.StateConditionType(
                        "pheno:casting", ctx -> com.aetherianartificer.pheno.combat.Casts.isCasting(ctx.entity())));
        // Consolidated environment query (weather/exposure/time/biome/dimension/effects in one block)
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EnvironmentConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.InWorkAreaConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.NearMarkerConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ExistsConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(new com.aetherianartificer.pheno.sex.SexConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(new com.aetherianartificer.pheno.sex.GenderConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(new com.aetherianartificer.pheno.mood.MoodConditionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.MarkStructureActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.RememberActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetSpawnActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DeliverActionType());
        // An accord letter is delivered to whoever it is handed to;
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.OtherConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.TimeOfDayConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.DimensionConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.BiomeConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.BlockAtConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EntityTypeConditionType("pheno:entity_type"));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EntityTypeConditionType("pheno:in_tag"));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.GamemodeConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.SubmergedInConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.InFluidConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.AttributeConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.DistanceFromCoordinatesConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.InventoryConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.VelocityConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.StatusEffectTagConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.StructureConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EntityInRadiusConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.BlockInRadiusConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.OnCooldownConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ConfigConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.HealthConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.StatusEffectConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EntityStateConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.FlagConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.SeekingConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.MoonPhaseConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.OriginConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.LogicConditionType(
                        "pheno:and",
                        com.aetherianartificer.pheno.condition.types.LogicConditionType.Mode.AND));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.LogicConditionType(
                        "pheno:or",
                        com.aetherianartificer.pheno.condition.types.LogicConditionType.Mode.OR));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.LogicConditionType(
                        "pheno:not",
                        com.aetherianartificer.pheno.condition.types.LogicConditionType.Mode.NOT));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.SinceSpawnConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ChanceConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ConstantConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.DimensionsConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.FluidHeightConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.PassengerRecursiveConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.CountConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ValueConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.SelectionTestConditionType(
                        "pheno:any",
                        com.aetherianartificer.pheno.condition.types.SelectionTestConditionType.Mode.ANY));
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.SelectionTestConditionType(
                        "pheno:none",
                        com.aetherianartificer.pheno.condition.types.SelectionTestConditionType.Mode.NONE));
    }

    static void registerBiEntityConditionTypes() {
        com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType[] simple = {
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:attack_target",
                        (a, t) -> a instanceof net.minecraft.world.entity.Mob m && m.getTarget() == t),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:attacker", (a, t) -> a.getLastHurtByMob() == t),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:summoner", (a, t) -> t.getUUID().equals(com.aetherianartificer.pheno.combat.Minions.ownerId(a))),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:allied", com.aetherianartificer.pheno.combat.Allies::areAllied),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:can_see", (a, t) -> a.hasLineOfSight(t)),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:owner",
                        (a, t) -> a instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwner() == t),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:riding", (a, t) -> a.getVehicle() == t),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:riding_root", (a, t) -> a.getRootVehicle() == t),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:riding_recursive", (a, t) -> {
                            net.minecraft.world.entity.Entity v = a.getVehicle();
                            while (v != null) {
                                if (v == t) return true;
                                v = v.getVehicle();
                            }
                            return false;
                        }),
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:equal", (a, t) -> a == t),
                // The actor is the target's kill-credit holder (Apugli prime_adversary).
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:prime_adversary", (a, t) -> t.getKillCredit() == a),
                // The friendly-fire pair. "Hostile" is the game's own Enemy marker rather than
                // a Townstead faction, so it covers modded monsters for free, and a mob already
                // hunting the actor counts even if it is not marked (a provoked golem, a
                // charmed neutral). Invert it for support abilities: everyone who is not
                // currently a threat to the actor.
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:hostile", (a, t) -> t instanceof net.minecraft.world.entity.monster.Enemy
                                || (t instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == a)),
        };
        for (var type : simple) {
            com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(type);
        }
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.DistanceBiConditionType());
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.RelativeRotationBiConditionType());

        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType(
                        "pheno:actor_condition", com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType.Scope.ACTOR));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType(
                        "pheno:target_condition", com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType.Scope.TARGET));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType(
                        "pheno:both", com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType.Scope.BOTH));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.BiLogicConditionType("pheno:and", com.aetherianartificer.pheno.condition.bientity.types.BiLogicConditionType.Mode.AND));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.BiLogicConditionType("pheno:or", com.aetherianartificer.pheno.condition.bientity.types.BiLogicConditionType.Mode.OR));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.BiLogicConditionType("pheno:not", com.aetherianartificer.pheno.condition.bientity.types.BiLogicConditionType.Mode.NOT));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType(
                        "pheno:either", com.aetherianartificer.pheno.condition.bientity.types.EntityScopedBiConditionType.Scope.EITHER));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.DirectionalBiConditionType(
                        "pheno:invert", com.aetherianartificer.pheno.condition.bientity.types.DirectionalBiConditionType.Mode.INVERT));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.DirectionalBiConditionType(
                        "pheno:undirected", com.aetherianartificer.pheno.condition.bientity.types.DirectionalBiConditionType.Mode.UNDIRECTED));
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.CompareDimensionsBiConditionType());
    }

    static void registerSelectorTypes() {
        com.aetherianartificer.pheno.selector.SelectorTypes.register(
                new com.aetherianartificer.pheno.selector.types.CommandSelectorType());
        com.aetherianartificer.pheno.selector.SelectorTypes.register(
                new com.aetherianartificer.pheno.selector.types.RaySelectorType());
        com.aetherianartificer.pheno.selector.SelectorTypes.register(
                new com.aetherianartificer.pheno.selector.types.ReservationSelectorType());
        com.aetherianartificer.pheno.selector.BlockSelectorTypes.register(
                new com.aetherianartificer.pheno.selector.types.RayBlockSelectorType());
        com.aetherianartificer.pheno.selector.BlockSelectorTypes.register(
                new com.aetherianartificer.pheno.selector.types.ConnectedBlockSelectorType());
        com.aetherianartificer.pheno.selector.BlockSelectorTypes.register(
                new com.aetherianartificer.pheno.selector.types.ColumnBlockSelectorType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.CountValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.IfValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.GameTimeValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.EventDamageValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.ResourceValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.NeedValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.BlockDataValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.ArithmeticValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.ProviderValueType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.EntityStateValueType(
                        "pheno:state_amount",
                        com.aetherianartificer.pheno.value.types.EntityStateValueType.Projection.AMOUNT));
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.EntityStateValueType(
                        "pheno:state_tier",
                        com.aetherianartificer.pheno.value.types.EntityStateValueType.Projection.TIER));
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.EntityStateValueType(
                        "pheno:state_remaining",
                        com.aetherianartificer.pheno.value.types.EntityStateValueType.Projection.REMAINING));
    }

    static void registerActionTypes() {
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ReserveActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ReleaseActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AtActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.cosmetic.WearCosmeticActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SpawnCloudActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.BeamActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.EmitGameEventActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ZombifyVillagerActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ApplyEffectActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.HealActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DamageActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.VelocityActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.JumpActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.LeapActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DashActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.WardActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ClearWardActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ScreenEffectActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.RetrieveItemActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.FireActionType(
                        com.aetherianartificer.pheno.action.types.FireActionType.IGNITE_KEY, true));
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.FireActionType(
                        com.aetherianartificer.pheno.action.types.FireActionType.EXTINGUISH_KEY, false));
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ChangeStateActionType(
                        "pheno:add_state",
                        com.aetherianartificer.pheno.action.types.ChangeStateActionType.Mode.ADD));
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ChangeStateActionType(
                        "pheno:set_state",
                        com.aetherianartificer.pheno.action.types.ChangeStateActionType.Mode.SET));
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ClearStateActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetToggleActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetFlagActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.GrantPowerActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SeekActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.StopSeekActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.TakeFromContainersActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ForecastActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ShowEffectsActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.LocateItemActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SwapArmorActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ReportBlocksActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.HandOverActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ShowHealthActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.FleeActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ShareDamageActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.FreezeActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ExhaustActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.FireProjectileActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ProjectileActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.TimedAttributeActionType());
        // Bi-entity actions (operate on actor=entity / target=other)
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ActorActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.TargetActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.InvertActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.MountActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.TameActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.UseItemOnActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetInLoveActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetAttackTargetActionType());
        // Entity actions (operate on the actor; some are player-only)
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AddXpActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ClearEffectActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.GiveActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.GainAirActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.RandomTeleportActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.TeleportActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetFallDistanceActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SwingHandActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.PlaySoundActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.WanderActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SpawnParticlesActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SpawnEntityActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ExplodeActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DismountActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DropInventoryActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.FeedActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ExecuteCommandActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.PassengerActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.RidingActionType());
        // Meta actions (combine / gate other actions of the same family)
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AndActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ChanceActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ChoiceActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DelayActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.IfElseActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.IfElseListActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.NothingActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SideActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.IfBientityActionType());
        // Bridges: run a block action at the actor's position / an item action on equipped gear
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.RunBlockActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.EquippedItemActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SetNoGravityActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.SpawnItemActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ItemCooldownActionType());
        registerBlockActionTypes();
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ChangeResourceActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ChangeNeedActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.ResourceTransferActionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ModLoadedConditionType());
        registerItemActionTypes();
    }

    static void registerItemActionTypes() {
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.ConsumeItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.DamageItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.HolderActionItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.RemoveEnchantmentItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.ResetRepairCostItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.EnchantItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.ChanceItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.AndItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.CooldownItemActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.action.item.types.ChangeDataItemActionType());
    }

    static void registerBlockActionTypes() {
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.SetBlockBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.AddBlockBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.BonemealBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.AccelerateBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ExplodeBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ModifyBlockStateBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ExecuteCommandBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.SpawnEntityBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.AreaOfEffectBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.OffsetBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.TeleportBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ScheduleTickBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.UseBlockBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.UseItemBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.RepeatBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ChangeBlockDataBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ItemActionBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.LootTableBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ReturnItemBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.PlaySoundBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.SpawnParticlesBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.LevelEventBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.IfElseBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.NothingBlockActionType());
    }

    /** Power types and the collection, resource and ability conditions the power engine owns. */
    static void registerPowerTypes() {
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ScaledPartPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.CosmeticFeaturePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.MetabolismPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.OverfeedPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.AttributePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.StepHeightPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.BuoyancyPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.WadePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.AbilityPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.FlightSpeedPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.DamageModifierPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.AttackModifierPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.GlowPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.OpacityPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ScalePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.HideFeaturePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ActiveAbilityPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ParticlePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.RestrictEquipmentPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.EntityGroupPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.DispositionGroupPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.CollectionPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.StartingEquipmentPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.AuraPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.EdiblePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ResourcePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.EffectImmunityPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.KeepInventoryPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ActionOverTimePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.DisableRegenPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.RestPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.StuckImmunityPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.TriggerPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.OverlayPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ModifierPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.PreventPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.MobsIgnorePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.CustomSoundPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.PreventSoundPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ScareMobPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.ModifyHarvestPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.StackingEffectPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.PreventGameEventPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.TogglePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.InventoryPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.RecipePowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.InnateToolPowerType());
        com.aetherianartificer.pheno.power.PowerTypes.register(
                new com.aetherianartificer.pheno.power.types.BlockBreakSpeedPowerType());
    }

    static void registerEngineTypes() {
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.LifeStageConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ClimateConditionType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.ClimateValueType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AdjustBodyTemperatureActionType(
                        com.aetherianartificer.pheno.action.types.AdjustBodyTemperatureActionType.WARM, true));
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AdjustBodyTemperatureActionType(
                        com.aetherianartificer.pheno.action.types.AdjustBodyTemperatureActionType.COOL, false));
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.EnergizeActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AdoptPetActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.PetRestActionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.SeasonConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ProfessionConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.RestingConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.HasPetConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.WouldEatConditionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.HydrateActionType());
        com.aetherianartificer.pheno.value.ValueTypes.register(
                new com.aetherianartificer.pheno.value.types.AirTemperatureValueType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.TakeItemsActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.DestroyBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.LowerFillLevelBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.SwapBestToolBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ShoveBlockActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.KeypressActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.AreaOfEffectActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.DisarmActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.action.types.WakeActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.InsertItemBlockActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.action.block.types.ExtractItemBlockActionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.HostileConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EmbodiedConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.WetConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.MovementConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EquippedItemConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.CompareResourceConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ToggledConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ResourceConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.NeedConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.EntityGroupConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.AbilityConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.collection.CollectionSizeConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.collection.CollectionHasConditionType());
        com.aetherianartificer.pheno.condition.ConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.ScaleConditionType());
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.collection.CollectionContainsConditionType());
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.collection.CollectionCountConditionType());
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.types.CompareScalesBiConditionType());
        com.aetherianartificer.pheno.selector.SelectorTypes.register(
                new com.aetherianartificer.pheno.collection.CollectionSelectorType());
        com.aetherianartificer.pheno.selector.BlockSelectorTypes.register(
                new com.aetherianartificer.pheno.collection.CollectionBlockSelectorType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.collection.ChangeCollectionActionType());
        com.aetherianartificer.pheno.action.ActionTypes.register(
                new com.aetherianartificer.pheno.collection.ForEachActionType());
        com.aetherianartificer.pheno.action.item.ItemActionTypes.register(
                new com.aetherianartificer.pheno.collection.ChangeCollectionItemActionType());
        com.aetherianartificer.pheno.action.block.BlockActionTypes.register(
                new com.aetherianartificer.pheno.collection.ChangeCollectionBlockActionType());
    }
}
