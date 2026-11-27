package com.aetherianartificer.pheno.api.v1.result;

/**
 * Outcome of registering an extension or one of its kinds. {@code key} is the kind's key, or the extension's mod id
 * for {@link com.aetherianartificer.pheno.api.v1.PhenoApiV1#register}. Every refusal is also logged.
 */
public record RegistrationResult(Status status, String key, String detail) {

    public RegistrationResult {
        key = key == null ? "" : key;
        detail = detail == null ? "" : detail;
    }

    /** Registered now, or (for an extension) queued to run once Pheno's own kinds are in. */
    public boolean applied() {
        return status == Status.REGISTERED || status == Status.QUEUED;
    }

    public String statusId() {
        return status.id();
    }

    public enum Status {
        /** Done. */
        REGISTERED("registered"),
        /** An extension registered before Pheno's own kinds were in; it runs as soon as they are. */
        QUEUED("queued"),
        /** Not {@code namespace:path} in lower case, or no parser was given. */
        INVALID_KEY("invalid_key"),
        /** The {@code pheno} namespace is Pheno's (and, by exception, Townstead's). */
        RESERVED_NAMESPACE("reserved_namespace"),
        /** Something registered this key first, and the first registration stays. */
        TAKEN("taken"),
        /** Data has started loading, so registration has closed; register during common setup. */
        CLOSED("closed"),
        ERROR("error");

        private final String id;

        Status(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }
    }
}
