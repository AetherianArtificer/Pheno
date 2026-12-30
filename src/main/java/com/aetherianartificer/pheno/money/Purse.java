package com.aetherianartificer.pheno.money;

/** Coins held by one owner, one balance per currency. Only its ledger changes the balances. */
public final class Purse {
    private final String owner;
    final long[] balance;
    final long[] paidOut;
    boolean closed;

    Purse(String owner, int currencies) {
        this.owner = owner;
        this.balance = new long[currencies];
        this.paidOut = new long[currencies];
    }

    public String owner() {
        return owner;
    }

    public long get(Currency c) {
        return balance[c.index()];
    }

    /** Coins paid out of this purse so far. */
    public long paidOut(Currency c) {
        return paidOut[c.index()];
    }

    public boolean closed() {
        return closed;
    }

    /** Total in value units at current currency values. */
    public double worth(Iterable<Currency> currencies) {
        double sum = 0;
        for (Currency c : currencies) sum += balance[c.index()] * c.value;
        return sum;
    }

    /** Stable across runs, so map order never depends on identity hashes. */
    @Override
    public int hashCode() {
        return owner.hashCode();
    }

    @Override
    public String toString() {
        return owner;
    }
}
