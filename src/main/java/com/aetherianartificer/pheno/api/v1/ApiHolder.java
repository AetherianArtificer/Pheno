package com.aetherianartificer.pheno.api.v1;

/** Lazily resolves the implementation named by {@link PhenoApiV1#IMPLEMENTATION}. */
final class ApiHolder {
    private static volatile PhenoApiV1 instance;

    private ApiHolder() {}

    static PhenoApiV1 get() {
        PhenoApiV1 api = instance;
        if (api == null) {
            synchronized (ApiHolder.class) {
                api = instance;
                if (api == null) {
                    try {
                        api = (PhenoApiV1) Class.forName(PhenoApiV1.IMPLEMENTATION).getDeclaredConstructor().newInstance();
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException("Pheno API implementation is missing", e);
                    }
                    instance = api;
                }
            }
        }
        return api;
    }
}
