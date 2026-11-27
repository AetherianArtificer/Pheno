package com.aetherianartificer.pheno.api.v1;

/** Something an entity does. Call {@link ActionContext#fail()} when it could not, so a sequence can react. */
@FunctionalInterface
public interface Action {

    void run(ActionContext ctx);
}
