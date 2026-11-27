package com.aetherianartificer.pheno.api.v1;

import com.google.gson.JsonObject;

/** Turns one JSON node (the whole object, {@code "type"} included) into a {@code T}. Null means invalid. */
@FunctionalInterface
public interface JsonParser<T> {

    T parse(JsonObject json);
}
