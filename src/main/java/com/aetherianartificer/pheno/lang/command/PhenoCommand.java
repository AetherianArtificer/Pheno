package com.aetherianartificer.pheno.lang.command;

import com.aetherianartificer.pheno.power.types.AbilityPowerType;
import com.aetherianartificer.pheno.capability.Capabilities;
import com.aetherianartificer.pheno.capability.CapabilityContribution;
import com.aetherianartificer.pheno.capability.CapabilityView;
import com.aetherianartificer.pheno.capability.Resolved;
import com.aetherianartificer.pheno.capability.ValueKind;
import com.aetherianartificer.pheno.condition.ConditionContext;
import com.aetherianartificer.pheno.power.Power;
import com.aetherianartificer.pheno.power.Powers;
import com.aetherianartificer.pheno.lang.PhenoDiagnostics;
import com.aetherianartificer.pheno.lang.compile.Diagnostic;
import com.aetherianartificer.pheno.lang.compile.Severity;
import com.aetherianartificer.pheno.lang.normalize.PhenoNormalizer;
import com.aetherianartificer.pheno.lang.schema.SchemaGen;
import com.aetherianartificer.pheno.need.Needs;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * {@code /pheno} authoring commands (op level 2). {@code /pheno validate} reports the
 * diagnostics from the most recent datapack compile, located by resource id and JSON path, so
 * authors can find unusable types without launching into the world and watching genes silently
 * disappear.
 */
public final class PhenoCommand {

    private static final int MAX_LINES = 60;
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_STATES = (c, builder) ->
            com.aetherianartificer.pheno.lang.command.QuotedSuggestions.suggest(com.aetherianartificer.pheno.state.EntityStates.definitions()
                    .keySet().stream().map(id -> "\"" + id + "\""), builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_NEEDS = (c, builder) ->
            SharedSuggestionProvider.suggestResource(Needs.definitions().keySet(), builder);

    private PhenoCommand() {}

    @FunctionalInterface
    private interface TargetResolver {
        Entity resolve(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
    }

    private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> stateTree(TargetResolver target) {
        return Commands.argument("state", StringArgumentType.string()).suggests(SUGGEST_STATES)
                .executes(c -> stateGet(c.getSource(), target.resolve(c), StringArgumentType.getString(c, "state")))
                .then(Commands.literal("clear").executes(c -> stateSet(c.getSource(), target.resolve(c),
                        StringArgumentType.getString(c, "state"), null, false)))
                .then(Commands.literal("set").then(Commands.argument("amount",
                        com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                        .executes(c -> stateSet(c.getSource(), target.resolve(c), StringArgumentType.getString(c, "state"),
                                com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "amount"), false))))
                .then(Commands.literal("add").then(Commands.argument("amount",
                        com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                        .executes(c -> stateSet(c.getSource(), target.resolve(c), StringArgumentType.getString(c, "state"),
                                com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "amount"), true))));
    }

    /** The living entity the player is looking at, else the nearest one. */
    private static Entity lookedAt(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Entity villager = com.aetherianartificer.pheno.lang.command.CommandTargets.lookedAtOrNearest(
                c.getSource().getPlayerOrException(), null);
        if (villager == null) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                    Component.translatable("command.pheno.state.no_target")).create();
        }
        return villager;
    }

    private static int stateGet(CommandSourceStack source, Entity target, String raw) {
        if (!(target instanceof LivingEntity living)) {
            source.sendFailure(Component.translatable("command.pheno.explain.invalid_target"));
            return 0;
        }
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || com.aetherianartificer.pheno.state.EntityStates.definition(id) == null) {
            source.sendFailure(Component.translatable("command.pheno.state.unknown", raw));
            return 0;
        }
        var resolved = com.aetherianartificer.pheno.state.EntityStates.resolve(living, id);
        if (!com.aetherianartificer.pheno.state.EntityStates.eligible(living, id)) {
            source.sendSuccess(() -> Component.translatable("command.pheno.state.ineligible",
                    target.getDisplayName(), id.toString()).withStyle(ChatFormatting.GRAY), false);
        } else if (!resolved.active()) {
            source.sendSuccess(() -> Component.translatable("command.pheno.state.inactive",
                    target.getDisplayName(), id.toString()).withStyle(ChatFormatting.GRAY), false);
        } else {
            source.sendSuccess(() -> Component.translatable("command.pheno.state.value",
                    target.getDisplayName(), id.toString(),
                    String.format(Locale.ROOT, "%.2f", resolved.amount()),
                    resolved.tier() == null ? "-" : resolved.tier(),
                    resolved.source() == null ? "-" : resolved.source().toString()), false);
        }
        return 1;
    }

    private static int stateSet(CommandSourceStack source, Entity target, String raw, Double amount, boolean add) {
        if (!(target instanceof LivingEntity living)) {
            source.sendFailure(Component.translatable("command.pheno.explain.invalid_target"));
            return 0;
        }
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || com.aetherianartificer.pheno.state.EntityStates.definition(id) == null) {
            source.sendFailure(Component.translatable("command.pheno.state.unknown", raw));
            return 0;
        }
        boolean done = amount == null
                ? com.aetherianartificer.pheno.state.EntityStates.clear(living, id, null)
                : add ? com.aetherianartificer.pheno.state.EntityStates.add(living, id, amount, 0, null)
                : com.aetherianartificer.pheno.state.EntityStates.set(living, id, amount, 0, null);
        if (!done) {
            source.sendFailure(Component.translatable("command.pheno.state.unwritable", id.toString(), target.getDisplayName()));
            return 0;
        }
        return stateGet(source, target, raw);
    }

    private static int needs(CommandSourceStack source, Entity target) {
        List<Needs.Reading> needs = target instanceof LivingEntity living ? Needs.of(living) : List.of();
        if (needs.isEmpty()) {
            source.sendFailure(Component.translatable("command.pheno.needs.none", target.getDisplayName()));
            return 0;
        }
        for (Needs.Reading need : needs) {
            source.sendSuccess(() -> Component.translatable("command.pheno.needs.value", target.getDisplayName(),
                    need.id().toString(), String.format(Locale.ROOT, "%.1f", need.value()),
                    String.format(Locale.ROOT, "%.0f", need.max()), need.band().isEmpty() ? "-" : need.band()), false);
        }
        return needs.size();
    }

    private static int needSet(CommandSourceStack source, Entity target, ResourceLocation id, double amount) {
        if (!(target instanceof LivingEntity living) || !Needs.set(living, id, amount)) {
            source.sendFailure(Component.translatable("command.pheno.needs.unwritable", id.toString(), target.getDisplayName()));
            return 0;
        }
        return needs(source, target);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext ctx) {
        dispatcher.register(Commands.literal("pheno")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("validate").executes(c -> validate(c.getSource())))
                .then(Commands.literal("state")
                        .then(Commands.literal("looking").then(stateTree(PhenoCommand::lookedAt)))
                        .then(Commands.argument("target", EntityArgument.entity())
                                .then(stateTree(c -> EntityArgument.getEntity(c, "target")))))
                .then(Commands.literal("needs")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(c -> needs(c.getSource(), EntityArgument.getEntity(c, "target")))
                                .then(Commands.argument("need", ResourceLocationArgument.id()).suggests(SUGGEST_NEEDS)
                                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg())
                                                .executes(c -> needSet(c.getSource(), EntityArgument.getEntity(c, "target"),
                                                        ResourceLocationArgument.getId(c, "need"),
                                                        DoubleArgumentType.getDouble(c, "amount")))))))
                .then(Commands.literal("explain")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(c -> explain(c.getSource(), EntityArgument.getEntity(c, "target")))))
                .then(Commands.literal("grant")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("power", StringArgumentType.string()).suggests(SUGGEST_DATA_POWERS)
                                        .executes(c -> grant(c.getSource(), EntityArgument.getEntities(c, "targets"),
                                                StringArgumentType.getString(c, "power"), true)))))
                .then(Commands.literal("revoke")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("power", StringArgumentType.string()).suggests(SUGGEST_DATA_POWERS)
                                        .executes(c -> grant(c.getSource(), EntityArgument.getEntities(c, "targets"),
                                                StringArgumentType.getString(c, "power"), false)))))
                .then(Commands.literal("powers")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(c -> powers(c.getSource(), EntityArgument.getEntity(c, "target")))))
                .then(Commands.literal("dump").executes(c -> dump(c.getSource())))
                .then(Commands.literal("patches").executes(c -> patches(c.getSource())))
                .then(Commands.literal("parity")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(c -> parity(c.getSource(), EntityArgument.getEntity(c, "target"))))));
    }


    /**
     * Cross-checks the additive capability layer against a direct legacy gene scan for ability
     * flags. This is the parity gate the plan calls for before any applier is made
     * capability-authoritative: it runs on demand (no hot-path cost) and confirms the mirrored
     * capabilities match what the genes actually express.
     */
    private static int parity(CommandSourceStack source, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            source.sendFailure(Component.translatable("command.pheno.parity.invalid_target"));
            return 0;
        }
        ConditionContext ctx = new ConditionContext(living);

        // Modifier parity: the capability apply-to-base fold vs a direct sequential gene fold on a
        // unit base. They match for the common single-op case; a mismatch is the fold-order delta
        // (capability does all adds then all multiplies; the legacy applier folded in gene order).
        java.util.Map<com.aetherianartificer.pheno.capability.CapabilityKey, java.util.List<com.aetherianartificer.pheno.power.types.ModifierPowerType.Instance>> byKey =
                new java.util.LinkedHashMap<>();
        for (Power power : Powers.active(living)) {
            if (power.component() instanceof com.aetherianartificer.pheno.power.types.ModifierPowerType.Instance m) {
                if (m.condition() != null && !m.condition().test(ctx)) continue;
                com.aetherianartificer.pheno.capability.CapabilityKey key =
                        com.aetherianartificer.pheno.modifier.ModifierCapability.key(m.modifier(), m.discriminator());
                byKey.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(m);
            }
        }
        for (var entry : byKey.entrySet()) {
            double sequential = 1.0;
            for (var m : entry.getValue()) {
                for (var mod : m.mods()) {
                    sequential = switch (mod.op()) {
                        case ADD -> sequential + mod.value();
                        case SET -> mod.value();
                        case MIN -> Math.min(sequential, mod.value());
                        case MAX -> Math.max(sequential, mod.value());
                        case MULTIPLY -> sequential * mod.value();
                    };
                }
            }
            final double seq = sequential;
            final double cap = Capabilities.applyToBase(living, 1.0, entry.getKey());
            final String path = entry.getKey().id().getPath();
            if (Math.abs(seq - cap) < 1.0e-4) {
                source.sendSuccess(() -> Component.translatable(
                        "command.pheno.parity.modifier.ok", path, cap)
                        .withStyle(ChatFormatting.GREEN), false);
            } else {
                source.sendSuccess(() -> Component.translatable(
                        "command.pheno.parity.modifier.order_delta", path, seq, cap)
                        .withStyle(ChatFormatting.YELLOW), false);
            }
        }

        Set<String> legacy = new TreeSet<>();
        for (Power power : Powers.active(living)) {
            if (power.component() instanceof AbilityPowerType.Instance ability) {
                if (ability.condition() == null || ability.condition().test(ctx)) {
                    legacy.add(ability.ability().key());
                }
            }
        }
        Set<String> capability = new TreeSet<>();
        for (Resolved r : Capabilities.resolve(living).map().values()) {
            if (r.key().kind() == ValueKind.FLAG && r.flag()) {
                String id = r.key().id().toString();
                int marker = id.indexOf(":ability/");
                if (marker >= 0) capability.add(id.substring(marker + ":ability/".length()));
            }
        }
        if (legacy.equals(capability)) {
            source.sendSuccess(() -> Component.translatable(
                    "command.pheno.parity.ok", legacy.size()).withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        Set<String> onlyLegacy = new TreeSet<>(legacy);
        onlyLegacy.removeAll(capability);
        Set<String> onlyCapability = new TreeSet<>(capability);
        onlyCapability.removeAll(legacy);
        source.sendSuccess(() -> Component.translatable("command.pheno.parity.mismatch")
                .withStyle(ChatFormatting.RED), false);
        if (!onlyLegacy.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(
                    "command.pheno.parity.only_genes", onlyLegacy)
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        if (!onlyCapability.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(
                    "command.pheno.parity.only_capabilities", onlyCapability)
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        return 0;
    }

    /** Every data patch, what it targets, and what it actually changed in the latest reload. */
    private static int patches(CommandSourceStack source) {
        var targets = com.aetherianartificer.pheno.data.DataPatches.targets();
        var provenance = com.aetherianartificer.pheno.data.DataPatches.provenance();
        source.sendSuccess(() -> Component.translatable("command.pheno.patches.heading", targets.size(),
                com.aetherianartificer.pheno.data.DataNamespaces.all().size())
                .withStyle(ChatFormatting.GOLD), false);
        for (var patch : targets.entrySet()) {
            for (var kind : patch.getValue().entrySet()) {
                for (ResourceLocation target : kind.getValue()) {
                    List<ResourceLocation> applied = provenance.getOrDefault(kind.getKey() + " " + target, List.of());
                    boolean hit = applied.contains(patch.getKey());
                    source.sendSuccess(() -> Component.translatable(hit
                                    ? "command.pheno.patches.applied" : "command.pheno.patches.missing",
                            patch.getKey().toString(), kind.getKey(), target.toString())
                            .withStyle(hit ? ChatFormatting.AQUA : ChatFormatting.GRAY), false);
                }
            }
        }
        return targets.size();
    }

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_DATA_POWERS = (c, b) ->
            QuotedSuggestions.suggest(com.aetherianartificer.pheno.power.data.DataPowers.powers().keySet().stream()
                    .map(id -> "\"" + id + "\""), b);

    /** Gives (or takes back) a data power to each living target, kept on the entity. */
    private static int grant(CommandSourceStack source, java.util.Collection<? extends Entity> targets, String raw, boolean give) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || (give && com.aetherianartificer.pheno.power.data.DataPowers.power(id) == null)) {
            source.sendFailure(Component.translatable("command.pheno.grant.unknown", raw));
            return 0;
        }
        int changed = 0;
        for (Entity target : targets) {
            if (!(target instanceof LivingEntity living)) continue;
            boolean did = give ? com.aetherianartificer.pheno.power.data.CommandGrants.grant(living, id)
                    : com.aetherianartificer.pheno.power.data.CommandGrants.revoke(living, id);
            if (did) changed++;
        }
        final int count = changed;
        source.sendSuccess(() -> Component.translatable(give ? "command.pheno.grant.success" : "command.pheno.revoke.success",
                id.toString(), count), true);
        return count;
    }

    /** Every power the target carries now, from every source. */
    private static int powers(CommandSourceStack source, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            source.sendFailure(Component.translatable("command.pheno.explain.invalid_target"));
            return 0;
        }
        var active = Powers.active(living);
        source.sendSuccess(() -> Component.translatable("command.pheno.powers.heading", target.getDisplayName(), active.size())
                .withStyle(ChatFormatting.GOLD), false);
        var granted = com.aetherianartificer.pheno.power.data.CommandGrants.granted(living);
        for (var power : active) {
            String type = power.component().typeKey();
            boolean byCommand = granted.contains(power.id());
            source.sendSuccess(() -> Component.translatable(byCommand ? "command.pheno.powers.entry.granted" : "command.pheno.powers.entry",
                    power.id().toString(), type).withStyle(ChatFormatting.AQUA), false);
        }
        return active.size();
    }

    private static int dump(CommandSourceStack source) {
        try {
            Path dir = phenoDir(source);
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("pack-report.json"),
                    PRETTY.toJson(com.aetherianartificer.pheno.api.impl.v1.ReloadReports.dump()), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("types-manifest.json"),
                    PRETTY.toJson(SchemaGen.manifest()), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("reference.md"), SchemaGen.markdown(), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("gene.schema.json"),
                    PRETTY.toJson(SchemaGen.jsonSchema()), StandardCharsets.UTF_8);
            source.sendSuccess(() -> Component.translatable("command.pheno.dump.success", dir.toString())
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        } catch (Exception ex) {
            source.sendFailure(Component.translatable("command.pheno.dump.failed", ex.getMessage()));
            return 0;
        }
    }

    private static Path phenoDir(CommandSourceStack source) {
        //? if >=1.21 {
        Path base = source.getServer().getServerDirectory();
        //?} else {
        /*Path base = source.getServer().getServerDirectory().toPath();
        *///?}
        return base.resolve("pheno");
    }


    private static int explain(CommandSourceStack source, Entity target) throws CommandSyntaxException {
        if (!(target instanceof LivingEntity living)) {
            source.sendFailure(Component.translatable("command.pheno.explain.invalid_target"));
            return 0;
        }
        CapabilityView view = Capabilities.resolve(living);
        if (view.map().isEmpty()) {
            source.sendSuccess(() -> Component.translatable(
                    "command.pheno.explain.none", target.getDisplayName())
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable(
                "command.pheno.explain.heading", target.getDisplayName())
                .withStyle(ChatFormatting.GOLD), false);
        for (Resolved r : view.map().values()) {
            Component value = r.key().kind() == ValueKind.FLAG
                    ? Component.translatable(r.flag()
                            ? "command.pheno.explain.value.on" : "command.pheno.explain.value.off")
                            .withStyle(ChatFormatting.WHITE)
                    : Component.literal(String.format(Locale.ROOT, "%.3f", r.number()))
                            .withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable(
                    "command.pheno.explain.capability", r.key().id(), value)
                    .withStyle(ChatFormatting.AQUA), false);
            for (CapabilityContribution c : r.applied()) {
                source.sendSuccess(() -> Component.translatable(
                        "command.pheno.explain.contribution.applied", contribution(c))
                        .withStyle(ChatFormatting.GREEN), false);
            }
            for (CapabilityContribution c : r.ignored()) {
                Component why = Component.translatable(c.active()
                        ? "command.pheno.explain.reason.overridden"
                        : "command.pheno.explain.reason.inactive");
                source.sendSuccess(() -> Component.translatable(
                        "command.pheno.explain.contribution.ignored", contribution(c), why)
                        .withStyle(ChatFormatting.DARK_GRAY), false);
            }
        }
        return 1;
    }

    private static String contribution(CapabilityContribution c) {
        String op = c.op().name().toLowerCase(Locale.ROOT);
        String val = c.key().kind() == ValueKind.FLAG ? "" : " " + String.format(Locale.ROOT, "%.3f", c.value());
        return c.provenance().render() + "  [" + op + val + "]";
    }

    private static int validate(CommandSourceStack source) {
        List<Diagnostic> all = PhenoDiagnostics.all();
        if (all.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.pheno.validate.clean")
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        int errors = PhenoDiagnostics.count(Severity.ERROR);
        int warnings = PhenoDiagnostics.count(Severity.WARNING);
        Component errorCount = Component.translatable(errors == 1
                ? "command.pheno.validate.error.one" : "command.pheno.validate.error.many", errors)
                .withStyle(ChatFormatting.RED);
        Component warningCount = Component.translatable(warnings == 1
                ? "command.pheno.validate.warning.one" : "command.pheno.validate.warning.many", warnings)
                .withStyle(ChatFormatting.YELLOW);
        source.sendSuccess(() -> Component.translatable(
                "command.pheno.validate.summary", errorCount, warningCount), false);
        int shown = 0;
        for (Diagnostic d : all) {
            if (shown++ >= MAX_LINES) {
                int remaining = all.size() - MAX_LINES;
                source.sendSuccess(() -> Component.translatable(
                        "command.pheno.validate.truncated", remaining)
                        .withStyle(ChatFormatting.GRAY), false);
                break;
            }
            source.sendSuccess(() -> line(d), false);
        }
        return errors > 0 ? 0 : 1;
    }

    private static Component line(Diagnostic d) {
        ChatFormatting colour = switch (d.severity()) {
            case ERROR -> ChatFormatting.RED;
            case WARNING -> ChatFormatting.YELLOW;
            case INFO -> ChatFormatting.AQUA;
            case HINT -> ChatFormatting.GRAY;
        };
        Component head = Component.literal(d.resource() + " " + d.jsonPath()).withStyle(ChatFormatting.GRAY);
        Component body = Component.literal(d.message()).withStyle(colour);
        Component out = Component.empty().append(head).append(Component.literal("  ")).append(body);
        if (d.suggestion() != null) {
            out = Component.empty().append(out)
                    .append(Component.literal("  " + d.suggestion()).withStyle(ChatFormatting.DARK_GRAY));
        }
        return out;
    }
}
