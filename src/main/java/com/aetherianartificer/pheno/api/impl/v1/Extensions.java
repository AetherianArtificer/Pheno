package com.aetherianartificer.pheno.api.impl.v1;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.api.v1.PhenoExtension;
import com.aetherianartificer.pheno.api.v1.result.RegistrationResult;
import com.aetherianartificer.pheno.api.v1.result.RegistrationResult.Status;

import java.util.ArrayList;
import java.util.List;

/**
 * When other mods' extensions run. A mod hands its extension over from its own common setup, which may come before or
 * after Pheno's. One handed over before Pheno's own kinds are in waits for them, so no extension ever runs first and
 * the result is the same whatever order the mods load in. Once data starts loading, registration is closed.
 */
public final class Extensions {

    private static final List<PhenoExtension> WAITING = new ArrayList<>();
    private static boolean ready;
    private static boolean closed;

    private Extensions() {}

    static synchronized RegistrationResult register(PhenoExtension extension) {
        if (extension == null) return new RegistrationResult(Status.INVALID_KEY, "", "no extension given");
        String modId = modId(extension);
        if (closed) {
            Pheno.LOGGER.warn("Pheno extension {} was handed over after data started loading; register during common setup", modId);
            return new RegistrationResult(Status.CLOSED, modId, "registration has closed");
        }
        if (!ready) {
            WAITING.add(extension);
            return new RegistrationResult(Status.QUEUED, modId, "runs once Pheno's own kinds are in");
        }
        return run(extension, modId);
    }

    /** Pheno's own kinds are in: run every extension that was waiting. Called at the end of Pheno's common setup. */
    public static synchronized void builtinsReady() {
        if (ready) return;
        ready = true;
        for (PhenoExtension extension : WAITING) run(extension, modId(extension));
        WAITING.clear();
    }

    /** Data is loading; nothing registered after this would be parsed. */
    public static synchronized void close() {
        if (closed) return;
        closed = true;
        for (PhenoExtension extension : WAITING) {
            Pheno.LOGGER.warn("Pheno extension {} never ran: Pheno's setup did not finish before data loaded", modId(extension));
        }
        WAITING.clear();
    }

    private static RegistrationResult run(PhenoExtension extension, String modId) {
        RegistrarImpl registrar = new RegistrarImpl(modId);
        try {
            extension.register(registrar);
            Pheno.LOGGER.info("Pheno extension {} registered {} kind(s)", modId, registrar.accepted());
            return new RegistrationResult(Status.REGISTERED, modId, registrar.accepted() + " kind(s)");
        } catch (RuntimeException | LinkageError e) {
            Pheno.LOGGER.error("Pheno extension {} failed while registering; what it registered before failing stays", modId, e);
            return new RegistrationResult(Status.ERROR, modId, String.valueOf(e));
        } finally {
            registrar.close();
        }
    }

    private static String modId(PhenoExtension extension) {
        try {
            String id = extension.modId();
            return id == null || id.isBlank() ? extension.getClass().getName() : id;
        } catch (RuntimeException e) {
            return extension.getClass().getName();
        }
    }
}
