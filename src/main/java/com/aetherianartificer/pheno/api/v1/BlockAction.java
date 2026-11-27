package com.aetherianartificer.pheno.api.v1;

/** Something done to a block. Call {@link BlockActionContext#fail()} when nothing came of it. */
@FunctionalInterface
public interface BlockAction {

    void run(BlockActionContext ctx);
}
