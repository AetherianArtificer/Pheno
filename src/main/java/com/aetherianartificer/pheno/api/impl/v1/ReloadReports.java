package com.aetherianartificer.pheno.api.impl.v1;

import com.aetherianartificer.pheno.api.v1.PackReports;
import com.aetherianartificer.pheno.lang.PhenoDiagnostics;
import com.aetherianartificer.pheno.lang.compile.Diagnostic;
import com.aetherianartificer.pheno.lang.compile.Severity;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public final class ReloadReports implements PackReports {
    public static final ReloadReports INSTANCE = new ReloadReports();
    private final Map<ResourceLocation,List<Entry>> sources = new TreeMap<>();

    private ReloadReports() {}

    @Override public synchronized void replace(ResourceLocation source, List<Entry> entries) {
        Objects.requireNonNull(source);
        var sorted = entries.stream().sorted(Comparator.comparing(Entry::resource)
                .thenComparing(Entry::path).thenComparing(Entry::status).thenComparing(Entry::message)).toList();
        var problems = new ArrayList<Diagnostic>();
        for (var item : sorted) {
            if (item.status() != Status.ERROR && item.status() != Status.WARNING) continue;
            var severity = item.status() == Status.ERROR ? Severity.ERROR : Severity.WARNING;
            var prefix = item.pack().isBlank() ? "" : "[" + item.pack() + "] ";
            problems.add(new Diagnostic(item.resource(),item.path(),severity,prefix + item.message(),
                    item.suggestion().isBlank() ? null : item.suggestion(),null));
        }
        if (sorted.isEmpty()) sources.remove(source);
        else sources.put(source,sorted);
        PhenoDiagnostics.replace("packs/" + source,problems);
    }

    @Override public synchronized Map<ResourceLocation,List<Entry>> snapshot() {
        return Collections.unmodifiableMap(new TreeMap<>(sources));
    }

    public static com.google.gson.JsonObject dump() {
        var root = new com.google.gson.JsonObject();
        root.addProperty("schema","pheno:pack_report/v1");
        var sources = new com.google.gson.JsonObject();
        INSTANCE.snapshot().forEach((source,entries) -> {
            var list = new com.google.gson.JsonArray();
            for (var entry : entries) {
                var item = new com.google.gson.JsonObject();
                item.addProperty("resource",entry.resource().toString());
                item.addProperty("pack",entry.pack());
                item.addProperty("path",entry.path());
                item.addProperty("status",entry.status().name().toLowerCase(Locale.ROOT));
                item.addProperty("message",entry.message());
                item.addProperty("suggestion",entry.suggestion());
                list.add(item);
            }
            sources.add(source.toString(),list);
        });
        root.add("sources",sources);
        return root;
    }
}
