package com.aetherianartificer.pheno.api;

import com.aetherianartificer.pheno.api.impl.v1.ReloadReports;
import com.aetherianartificer.pheno.api.v1.PackReports.*;
import com.aetherianartificer.pheno.lang.PhenoDiagnostics;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PackReportsTest {
    @Test void sourceIsolationAndDiagnosticFiltering() {
        var a=ResourceLocation.tryParse("test:a");
        var b=ResourceLocation.tryParse("test:b");
        var reports=ReloadReports.INSTANCE;
        try {
            var skipped=new Entry(a,"base","$.mod",Status.SKIPPED,"Missing optional mod","");
            var error=new Entry(b,"overlay","$.attach.when",Status.ERROR,"Invalid condition","Check type");
            reports.replace(a,List.of(error,skipped));
            reports.replace(b,List.of(skipped));
            assertEquals(List.of(skipped,error),reports.snapshot().get(a));
            assertEquals(1,PhenoDiagnostics.all().stream().filter(d->d.resource().equals(b)).count());
            assertTrue(ReloadReports.dump().toString().contains("Check type"));
            assertThrows(UnsupportedOperationException.class,()->reports.snapshot().get(a).clear());
            reports.replace(a,List.of());
            assertFalse(PhenoDiagnostics.all().stream().anyMatch(d->d.resource().equals(b)));
            assertEquals(List.of(skipped),reports.snapshot().get(b));
        } finally {
            reports.replace(a,List.of());
            reports.replace(b,List.of());
        }
    }
}
