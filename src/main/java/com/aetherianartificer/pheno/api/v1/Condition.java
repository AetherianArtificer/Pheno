package com.aetherianartificer.pheno.api.v1;

/** A yes/no question about an entity. */
@FunctionalInterface
public interface Condition {

    boolean test(ConditionContext ctx);

    /**
     * Whether this condition can answer for a subject: someone asked about who is not in the world, so has no entity.
     * Off by default, in which case it reads as false for a subject. Turn it on with {@link #subjectAware}.
     */
    default boolean supportsSubject() {
        return false;
    }

    /** The same condition, marked as able to answer for a subject. */
    static Condition subjectAware(Condition condition) {
        return new Condition() {
            @Override
            public boolean test(ConditionContext ctx) {
                return condition.test(ctx);
            }

            @Override
            public boolean supportsSubject() {
                return true;
            }
        };
    }
}
