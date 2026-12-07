package com.github.timepsilon.debt;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtMathTest {
    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void sumsConsecutiveSnapshots() {
        assertEquals(3, DebtMath.onlineSeconds(List.of(T0, T0.plusSeconds(1), T0.plusSeconds(2), T0.plusSeconds(3))));
    }

    @Test
    void gapOfTenSecondsStillCountsButLongerOnesDoNot() {
        // 5s online, 10s gap (counted), 11s gap (offline), 2s online
        List<Instant> snapshots = List.of(
                T0, T0.plusSeconds(5),
                T0.plusSeconds(15),
                T0.plusSeconds(26),
                T0.plusSeconds(28));
        assertEquals(5 + 10 + 2, DebtMath.onlineSeconds(snapshots));
    }

    @Test
    void roundsToTheSecond() {
        assertEquals(2, DebtMath.onlineSeconds(List.of(T0, T0.plusMillis(1400), T0.plusMillis(2000))) );
        assertEquals(0, DebtMath.onlineSeconds(List.of(T0)));
        assertEquals(0, DebtMath.onlineSeconds(List.of()));
    }

    @Test
    void oneHourOfBankruptcyBecomesOneHourTwentyWithDefaults() {
        // 0s played + 1h flat, +30% -> 1h18
        assertEquals(4680, DebtMath.effectiveDebt(0, 3600, 0.3));
        assertEquals(7200 + 3600, DebtMath.effectiveDebt(7200, 3600, 0));
    }

    @Test
    void sctPenaltyStopsTheRitualAtMinusOneHundredPercent() {
        assertEquals(0, DebtMath.sctModifier(0), 1e-9);
        assertEquals(-0.2, DebtMath.sctModifier(2), 1e-9);
        assertEquals(-1.0, DebtMath.sctModifier(12), 1e-9);
        assertTrue(DebtMath.canStartRitual(9));
        assertFalse(DebtMath.canStartRitual(10));
    }
}
