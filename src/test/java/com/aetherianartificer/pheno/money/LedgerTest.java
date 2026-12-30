package com.aetherianartificer.pheno.money;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class LedgerTest {
    private static final Reason START = Reason.of("test:start");
    private static final Reason SALE = Reason.of("test:sale");
    private static final Reason FEE = Reason.of("test:fee");

    @Test
    void mintTransferBurnBalance() {
        Ledger l = new Ledger();
        Currency e = l.currency("emerald", Currency.Kind.EMERALD, 1.0);
        Purse a = l.purse("a");
        Purse b = l.purse("b");
        l.mint(a, e, 100, START);
        assertTrue(l.transfer(a, b, e, 40, SALE));
        assertFalse(l.transfer(a, b, e, 61, SALE));
        l.burn(b, e, 5, FEE);
        assertEquals(60, a.get(e));
        assertEquals(35, b.get(e));
        assertEquals(100, l.minted(e, START));
        assertEquals(40, l.moved(e, SALE));
        assertEquals(5, l.burned(e, FEE));
        assertTrue(l.check().ok());
        assertEquals(List.of(SALE), l.transferReasons());
    }

    @Test
    void burnAboveBalanceFails() {
        Ledger l = new Ledger();
        Currency e = l.currency("emerald", Currency.Kind.EMERALD, 1.0);
        Purse a = l.purse("a");
        assertThrows(IllegalStateException.class, () -> l.burn(a, e, 1, FEE));
        assertThrows(IllegalArgumentException.class, () -> l.transfer(a, a, e, -1, SALE));
        assertThrows(IllegalArgumentException.class, () -> l.transfer(a, a, e, 1, null));
    }

    @Test
    void checksAreRecordedByDay() {
        Ledger l = new Ledger();
        Currency e = l.currency("emerald", Currency.Kind.EMERALD, 1.0);
        Purse a = l.purse("a");
        l.day(3);
        l.mint(a, e, 7, START);
        l.verify();
        assertTrue(l.checkOn(3).ok());
        assertEquals(7, l.checkOn(3).held()[e.index()]);
        assertNull(l.firstFailure());
    }

    @Test
    void listenersSeeTransfers() {
        Ledger l = new Ledger();
        Currency e = l.currency("emerald", Currency.Kind.EMERALD, 1.0);
        Purse a = l.purse("a");
        Purse b = l.purse("b");
        List<Ledger.Transfer> seen = new ArrayList<>();
        l.listen(seen::add);
        l.mint(a, e, 10, START);
        l.transfer(a, b, e, 4, SALE);
        assertEquals(1, seen.size());
        assertEquals(SALE, seen.get(0).reason());
    }

    @Test
    void snapshotRoundTrip() {
        Ledger l = new Ledger();
        Currency e = l.currency("emerald", Currency.Kind.EMERALD, 1.0);
        Currency c = l.currency("crown", Currency.Kind.FIAT, 1.0);
        Purse a = l.purse("a");
        Purse b = l.purse("b");
        l.mint(a, e, 50, START);
        l.mint(b, c, 9, START);
        l.transfer(a, b, e, 20, SALE);
        l.updateValue(c, 10, 9, true);
        Ledger r = Ledger.restore(l.snapshot());
        Currency e2 = r.currency("emerald");
        assertEquals(30, r.purses().get(0).get(e2));
        assertEquals(20, r.moved(e2, SALE));
        assertEquals(50, r.minted(e2));
        assertTrue(r.check().ok());
    }

    @Test
    void closedPurseHoldsNothing() {
        Ledger l = new Ledger();
        Currency e = l.currency("emerald", Currency.Kind.EMERALD, 1.0);
        Purse a = l.purse("a");
        l.close(a);
        assertThrows(IllegalStateException.class, () -> l.mint(a, e, 1, START));
    }

    @Test
    void valueStaysInBounds() {
        Ledger l = new Ledger();
        Currency c = l.currency("crown", Currency.Kind.FIAT, 1.0);
        l.updateValue(c, 10, 100, true);
        for (int i = 0; i < 5000; i++) l.updateValue(c, 10, 1_000_000, false);
        assertEquals(Currency.MIN_RATE, c.rate(), 1e-9);
    }

    private static final String CORE = "src/main/java/com/aetherianartificer/pheno/money";

    @Test
    void moneyCoreUsesNoMinecraft() throws IOException {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve(CORE))) dir = dir.getParent();
        assertNotNull(dir, "money sources not found");
        dir = dir.resolve(CORE);
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : (Iterable<Path>) files::iterator) {
                for (String line : Files.readAllLines(f)) {
                    if (line.startsWith("import ")) assertTrue(line.startsWith("import java."), f.getFileName() + ": " + line);
                }
            }
        }
    }
}
