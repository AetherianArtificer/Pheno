package com.aetherianartificer.pheno.api.v1;

/** A number read from the world, for comparisons and amounts. */
@FunctionalInterface
public interface Value {

    double get(ValueContext ctx);
}
