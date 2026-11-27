package com.aetherianartificer.pheno.api.v1;

/** Something done to an item stack. */
@FunctionalInterface
public interface ItemAction {

    void run(ItemActionContext ctx);
}
