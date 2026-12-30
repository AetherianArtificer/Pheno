package com.aetherianartificer.pheno.api.v1;

import com.aetherianartificer.pheno.api.v1.result.RegistrationResult;

/**
 * Pheno's stable extension surface, version 1: how another mod adds its own kinds of action, condition, value and
 * power to Pheno's JSON, and reads back what they granted. Pheno knows nothing about the mods that use it.
 *
 * <p>Contract, in full:
 * <ul>
 *   <li>Everything reachable from here lives in {@code com.aetherianartificer.pheno.api.v1} and names only
 *       {@code java.*}, {@code net.minecraft.*}, {@code com.google.gson.*} and itself. No loader type and no internal
 *       Pheno type crosses this boundary; a test enforces it.</li>
 *   <li>A preview while Pheno is 0.x: it may still change between releases, and the release notes say how.
 *       From Pheno 1.0 it is frozen: methods are added, never removed or re-signatured, and new interface methods carry
 *       {@code default} bodies. {@link #getApiVersion()} changes only on a breaking change, which v1 never makes after
 *       1.0; {@link #getApiRevision()} increases with every addition, and the release notes say what each revision
 *       added.</li>
 *   <li>Kinds are registered by a {@link PhenoExtension} handed to {@link #register} during common setup. Gate that
 *       call on Pheno being loaded, as with any optional dependency.</li>
 *   <li>Every registration returns a {@link RegistrationResult} with a status; a refusal is also logged.</li>
 *   <li>Keys are {@code namespace:path}, in lower case. The {@code pheno} namespace belongs to Pheno (and, by exception,
 *       Townstead). A key registered twice keeps the first registration.</li>
 *   <li>A parser that throws or returns null drops that node, as a bad data file would. A node that throws while it
 *       runs is logged once and does nothing. Neither reaches the game.</li>
 *   <li>Parsing runs when data loads. Nodes run on the server thread, and on the bearer's client for the few kinds
 *       Pheno predicts there (ability conditions).</li>
 *   <li>Context reads may return null where their Javadoc says so. They run every tick, too often to wrap in
 *       {@code Optional}. Everything else here is total: an empty list, never null.</li>
 * </ul>
 */
public interface PhenoApiV1 {

    /** The implementation Pheno installs. Resolved lazily; a consumer never names it. */
    String IMPLEMENTATION = "com.aetherianartificer.pheno.api.impl.v1.PhenoApiV1Impl";

    /** The live API. Throws {@link IllegalStateException} if Pheno is not installed. */
    static PhenoApiV1 get() {
        return ApiHolder.get();
    }

    /** Breaking-change generation. Always {@code 1} for this package. */
    int getApiVersion();

    /** Additive-change counter. Probe it once and cache the answer. */
    int getApiRevision();

    /** Reload diagnostics for other mods. Available since revision 2. */
    default java.util.Optional<PackReports> packReports() { return java.util.Optional.empty(); }

    /** Pheno's own version string, for logs. */
    String getModVersion();

    /**
     * Hands Pheno a mod's kinds. Call it from common setup. It runs the extension after Pheno's own kinds are in: now
     * if they already are ({@code REGISTERED}), else as soon as they are ({@code QUEUED}). Once data starts loading,
     * registration is closed ({@code CLOSED}).
     */
    RegistrationResult register(PhenoExtension extension);

    /** Parse and run Pheno nodes from a mod's own code, and inside an extension's own nodes. */
    Nodes nodes();

    /** The powers an entity carries. */
    Powers powers();

    /** The needs entities carry. Available since revision 3. */
    default java.util.Optional<Needs> needs() { return java.util.Optional.empty(); }

    /** Answers Pheno asks of the mods around it (flags, readings, carriers, lost parts). */
    Hooks hooks();
}
