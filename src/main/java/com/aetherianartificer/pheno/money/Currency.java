package com.aetherianartificer.pheno.money;

/**
 * A currency. Its value is in value units per coin; one value unit is one cent of base value.
 * Prices in this currency are base value divided by the current value.
 */
public final class Currency {
    public enum Kind { EMERALD, BACKED, FIAT }

    public static final double MIN_RATE = 0.1;
    public static final double MAX_RATE = 10.0;
    public static final double DAILY_DRIFT = 0.003;

    private final int index;
    private final String key;
    private final Kind kind;
    private final double baseValue;
    double value;
    /** Capacity-to-supply scale, set so the value equals the base value at calibration. */
    double scale = Double.NaN;

    Currency(int index, String key, Kind kind, double baseValue) {
        this.index = index;
        this.key = key;
        this.kind = kind;
        this.baseValue = baseValue;
        this.value = baseValue;
    }

    /** Position in its ledger, from 0. */
    public int index() {
        return index;
    }

    public String key() {
        return key;
    }

    public Kind kind() {
        return kind;
    }

    public double baseValue() {
        return baseValue;
    }

    public double value() {
        return value;
    }

    public double rate() {
        return value / baseValue;
    }

    @Override
    public String toString() {
        return key;
    }
}
