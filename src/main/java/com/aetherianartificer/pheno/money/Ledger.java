package com.aetherianartificer.pheno.money;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * The only place coins move. Coins enter by mint and leave by burn, each with a reason. Every other change is
 * a transfer with a reason, so the coins in all purses always equal minted minus burned. {@link #check()} proves it.
 */
public final class Ledger {
    private final List<Currency> currencies = new ArrayList<>();
    private final List<Purse> purses = new ArrayList<>();
    private final List<TransferListener> listeners = new ArrayList<>();
    private final NavigableMap<Integer, Check> checks = new TreeMap<>();
    private final Map<Reason, long[]> mintedBy = new HashMap<>();
    private final Map<Reason, long[]> burnedBy = new HashMap<>();
    private final Map<Reason, long[]> movedBy = new HashMap<>();
    private long[] minted = new long[0];
    private long[] burned = new long[0];
    private long[] moved = new long[0];
    private boolean sealed;
    private int day;

    /** Adds a currency. All currencies come before the first purse. */
    public Currency currency(String key, Currency.Kind kind, double baseValue) {
        if (sealed) throw new IllegalStateException("Create all currencies before the first purse");
        for (Currency c : currencies) if (c.key().equals(key)) throw new IllegalArgumentException("Currency exists: " + key);
        Currency c = new Currency(currencies.size(), key, kind, baseValue);
        currencies.add(c);
        minted = new long[currencies.size()];
        burned = new long[currencies.size()];
        moved = new long[currencies.size()];
        return c;
    }

    public List<Currency> currencies() {
        return Collections.unmodifiableList(currencies);
    }

    public Currency currency(String key) {
        for (Currency c : currencies) if (c.key().equals(key)) return c;
        return null;
    }

    public Purse purse(String owner) {
        sealed = true;
        Purse p = new Purse(owner, currencies.size());
        purses.add(p);
        return p;
    }

    public List<Purse> purses() {
        return Collections.unmodifiableList(purses);
    }

    /** Takes an empty purse off the books. Its owner is gone and it never holds coin again. */
    public void close(Purse p) {
        for (long b : p.balance) if (b != 0) throw new IllegalStateException("Purse not empty: " + p.owner());
        p.closed = true;
        purses.remove(p);
    }

    public void listen(TransferListener l) {
        listeners.add(l);
    }

    /** The day stamped on transfers and checks from now on. */
    public void day(int day) {
        this.day = day;
    }

    public int day() {
        return day;
    }

    /** Moves coin between purses. Returns false, and moves nothing, if the payer is short. */
    public boolean transfer(Purse from, Purse to, Currency c, long amount, Reason reason) {
        if (amount < 0) throw new IllegalArgumentException("Negative transfer");
        if (reason == null) throw new IllegalArgumentException("Transfer needs a reason");
        if (amount == 0) return true;
        int i = c.index();
        if (from.balance[i] < amount) return false;
        live(from);
        live(to);
        from.balance[i] -= amount;
        from.paidOut[i] += amount;
        to.balance[i] += amount;
        moved[i] += amount;
        movedBy.computeIfAbsent(reason, k -> new long[currencies.size()])[i] += amount;
        if (!listeners.isEmpty()) {
            Transfer t = new Transfer(day, from, to, c, amount, reason);
            for (TransferListener l : listeners) l.onTransfer(t);
        }
        return true;
    }

    public void mint(Purse to, Currency c, long amount, Reason reason) {
        if (reason == null) throw new IllegalArgumentException("Mint needs a reason");
        if (amount <= 0) return;
        live(to);
        to.balance[c.index()] += amount;
        minted[c.index()] += amount;
        mintedBy.computeIfAbsent(reason, k -> new long[currencies.size()])[c.index()] += amount;
    }

    public void burn(Purse from, Currency c, long amount, Reason reason) {
        if (reason == null) throw new IllegalArgumentException("Burn needs a reason");
        if (amount <= 0) return;
        if (from.balance[c.index()] < amount) throw new IllegalStateException("Burn above balance in " + from.owner());
        from.balance[c.index()] -= amount;
        burned[c.index()] += amount;
        burnedBy.computeIfAbsent(reason, k -> new long[currencies.size()])[c.index()] += amount;
    }

    private static void live(Purse p) {
        if (p.closed) throw new IllegalStateException("Purse closed: " + p.owner());
    }

    public long circulating(Currency c) {
        long sum = 0;
        for (Purse p : purses) sum += p.balance[c.index()];
        return sum;
    }

    public long minted(Currency c) {
        return minted[c.index()];
    }

    public long burned(Currency c) {
        return burned[c.index()];
    }

    public long moved(Currency c) {
        return moved[c.index()];
    }

    public long minted(Currency c, Reason r) {
        long[] a = mintedBy.get(r);
        return a == null ? 0 : a[c.index()];
    }

    public long burned(Currency c, Reason r) {
        long[] a = burnedBy.get(r);
        return a == null ? 0 : a[c.index()];
    }

    public long moved(Currency c, Reason r) {
        long[] a = movedBy.get(r);
        return a == null ? 0 : a[c.index()];
    }

    /** Reasons with any mint, in id order. */
    public List<Reason> mintReasons() {
        return sorted(mintedBy);
    }

    public List<Reason> burnReasons() {
        return sorted(burnedBy);
    }

    public List<Reason> transferReasons() {
        return sorted(movedBy);
    }

    /** Checks that coins in all purses equal minted minus burned and that no balance is below zero, and records the result for today. */
    public Check check() {
        int n = currencies.size();
        long[] held = new long[n];
        String problem = null;
        for (Currency c : currencies) {
            held[c.index()] = circulating(c);
            long expected = minted[c.index()] - burned[c.index()];
            if (problem == null && expected != held[c.index()]) {
                problem = "Ledger broken for " + c + ": expected " + expected + ", found " + held[c.index()];
            }
            if (problem == null) {
                for (Purse p : purses) {
                    if (p.balance[c.index()] < 0) {
                        problem = "Negative balance in " + p.owner();
                        break;
                    }
                }
            }
        }
        Check result = new Check(day, problem == null, problem, minted.clone(), burned.clone(), held);
        checks.put(day, result);
        return result;
    }

    /** Runs {@link #check()} and throws on the first mismatch. */
    public void verify() {
        Check c = check();
        if (!c.ok()) throw new IllegalStateException(c.problem());
    }

    /** The check recorded on a day, or null if none ran that day. */
    public Check checkOn(int day) {
        return checks.get(day);
    }

    /** The first failed check, or null. */
    public Check firstFailure() {
        for (Check c : checks.values()) if (!c.ok()) return c;
        return null;
    }

    /**
     * Moves a currency's value toward capacity over money supply. Capacity is the working people paid in that
     * currency. Minting lowers the value and growth raises it. The move is capped per day and stays in bounds.
     */
    public void updateValue(Currency c, double capacity, double supply, boolean calibrate) {
        if (supply <= 0 || capacity <= 0) return;
        if (calibrate || Double.isNaN(c.scale)) {
            c.scale = c.value * supply / capacity;
            return;
        }
        double target = c.scale * capacity / supply;
        double lo = c.value * (1 - Currency.DAILY_DRIFT);
        double hi = c.value * (1 + Currency.DAILY_DRIFT);
        double next = Math.max(lo, Math.min(hi, target));
        c.value = Math.max(c.baseValue() * Currency.MIN_RATE, Math.min(c.baseValue() * Currency.MAX_RATE, next));
    }

    /** Sets a currency's value directly, inside its bounds. For hosts that set rates by their own rule. */
    public void setValue(Currency c, double value) {
        c.value = Math.max(c.baseValue() * Currency.MIN_RATE, Math.min(c.baseValue() * Currency.MAX_RATE, value));
    }

    public Snapshot snapshot() {
        List<Snapshot.CurrencyState> cs = new ArrayList<>();
        for (Currency c : currencies) cs.add(new Snapshot.CurrencyState(c.key(), c.kind(), c.baseValue(), c.value, c.scale));
        List<Snapshot.PurseState> ps = new ArrayList<>();
        for (Purse p : purses) ps.add(new Snapshot.PurseState(p.owner(), p.balance.clone(), p.paidOut.clone()));
        return new Snapshot(day, cs, ps, copy(mintedBy), copy(burnedBy), copy(movedBy), moved.clone());
    }

    /** Rebuilds a ledger. Purses come back in snapshot order; look them up by owner. */
    public static Ledger restore(Snapshot s) {
        Ledger l = new Ledger();
        for (Snapshot.CurrencyState c : s.currencies()) {
            Currency cur = l.currency(c.key(), c.kind(), c.baseValue());
            cur.value = c.value();
            cur.scale = c.scale();
        }
        for (Snapshot.PurseState p : s.purses()) {
            Purse purse = l.purse(p.owner());
            System.arraycopy(p.balance(), 0, purse.balance, 0, purse.balance.length);
            System.arraycopy(p.paidOut(), 0, purse.paidOut, 0, purse.paidOut.length);
        }
        for (Map.Entry<String, long[]> e : s.mintedBy().entrySet()) add(l.mintedBy, l.minted, e);
        for (Map.Entry<String, long[]> e : s.burnedBy().entrySet()) add(l.burnedBy, l.burned, e);
        for (Map.Entry<String, long[]> e : s.movedBy().entrySet()) l.movedBy.put(Reason.of(e.getKey()), e.getValue().clone());
        System.arraycopy(s.moved(), 0, l.moved, 0, l.moved.length);
        l.day = s.day();
        return l;
    }

    private static void add(Map<Reason, long[]> by, long[] total, Map.Entry<String, long[]> e) {
        long[] v = e.getValue().clone();
        by.put(Reason.of(e.getKey()), v);
        for (int i = 0; i < total.length; i++) total[i] += v[i];
    }

    private static List<Reason> sorted(Map<Reason, long[]> by) {
        List<Reason> out = new ArrayList<>(by.keySet());
        Collections.sort(out);
        return out;
    }

    private static Map<String, long[]> copy(Map<Reason, long[]> by) {
        Map<String, long[]> out = new TreeMap<>();
        for (Map.Entry<Reason, long[]> e : by.entrySet()) out.put(e.getKey().id(), e.getValue().clone());
        return out;
    }

    /** One transfer, as listeners see it. */
    public record Transfer(int day, Purse from, Purse to, Currency currency, long amount, Reason reason) {}

    public interface TransferListener {
        void onTransfer(Transfer t);
    }

    /** A ledger check: totals by currency index on that day, and the first problem found, if any. */
    public record Check(int day, boolean ok, String problem, long[] minted, long[] burned, long[] held) {}

    /** Everything a host needs to save and rebuild a ledger. */
    public record Snapshot(int day, List<CurrencyState> currencies, List<PurseState> purses,
                           Map<String, long[]> mintedBy, Map<String, long[]> burnedBy, Map<String, long[]> movedBy, long[] moved) {
        public record CurrencyState(String key, Currency.Kind kind, double baseValue, double value, double scale) {}

        public record PurseState(String owner, long[] balance, long[] paidOut) {}
    }
}
