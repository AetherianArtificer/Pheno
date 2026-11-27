package com.aetherianartificer.pheno.action.types;

import com.aetherianartificer.pheno.action.Action;
import com.aetherianartificer.pheno.action.ActionType;
import com.google.gson.JsonObject;

/**
 * Does nothing (Apoli's meta {@code nothing}); useful as an explicit no-op branch.
 *
 * <p>JSON: {@code { "type":"pheno:nothing" }}</p>
 */
public final class NothingActionType implements ActionType {

    public static final String KEY = "pheno:nothing";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Action parse(JsonObject json) {
        return ctx -> {};
    }
}
