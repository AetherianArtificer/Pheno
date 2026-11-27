package com.aetherianartificer.pheno.api.v1;

/**
 * A mod's kinds, handed to Pheno with {@link PhenoApiV1#register}. Call that from common setup, behind your own check
 * that Pheno is loaded, so this class and anything only it refers to are never loaded without Pheno.
 *
 * <p>{@link #register} runs once, on the main thread, after Pheno's own kinds and before any data loads, whichever
 * mod's setup happens to run first. The registrar closes when it returns, so register everything there.</p>
 */
public interface PhenoExtension {

    /** The registering mod's id, for logs and for the rule on the {@code pheno} namespace. */
    String modId();

    void register(Registrar registrar);
}
