package com.aetherianartificer.pheno.api.v1;

import net.minecraft.resources.ResourceLocation;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Optional since API revision 2. Publish a complete snapshot after each successful reload. */
public interface PackReports {
    enum Status { LOADED, SKIPPED, WARNING, ERROR }

    record Entry(ResourceLocation resource, String pack, String path, Status status, String message, String suggestion) {
        public Entry {
            Objects.requireNonNull(resource);
            Objects.requireNonNull(status);
            Objects.requireNonNull(pack);
            Objects.requireNonNull(suggestion);
            if (path.isBlank() || message.isBlank()) throw new IllegalArgumentException("Missing path or message");
        }
    }

    /** Use a source owned by the reporting mod. An empty list clears that source. */
    void replace(ResourceLocation source, List<Entry> entries);

    Map<ResourceLocation, List<Entry>> snapshot();
}
