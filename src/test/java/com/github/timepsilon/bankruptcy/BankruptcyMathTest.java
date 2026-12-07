package com.github.timepsilon.bankruptcy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankruptcyMathTest {

    @Test
    void noMalusBeforeTheInitialDebtIsExceededByOneStep() {
        assertEquals(0, BankruptcyMath.malusLevel(3600, 3600, 300));
        assertEquals(0, BankruptcyMath.malusLevel(3899, 3600, 300));
        assertEquals(1, BankruptcyMath.malusLevel(3900, 3600, 300));
        assertEquals(3, BankruptcyMath.malusLevel(4500, 3600, 300));
        assertEquals(0, BankruptcyMath.malusLevel(100, 3600, 300));
    }

    @Test
    void earningsPayTheDebtBack() {
        assertEquals(500, BankruptcyMath.repayment(500, 4000));
        assertEquals(4000, BankruptcyMath.repayment(9000, 4000));
        assertEquals(0, BankruptcyMath.repayment(0, 4000));
        assertEquals(0, BankruptcyMath.repayment(500, 0));
    }

    @Test
    void oneMinuteOfPlayConsumesFourMinutesOfDebt() {
        long debt = 3600;
        for (int second = 0; second < 60; second++) debt = BankruptcyMath.growth(debt, 1, 4);
        assertEquals(3600 + 4 * 60, debt);
    }

    @Test
    void bankruptcyBecomesFinalAtTheLimit() {
        assertFalse(BankruptcyMath.isPermanent(35999, 36000));
        assertTrue(BankruptcyMath.isPermanent(36000, 36000));
    }

    @Test
    void scaleGrowsWithTheLogOfTheTimePlayed() {
        assertEquals(0, BankruptcyMath.scale(0, 20, 2), 1e-9);
        assertEquals(1, BankruptcyMath.scale(20, 20, 2), 1e-9);   // reference hours: +1
        assertEquals(2, BankruptcyMath.scale(60, 20, 2), 1e-9);   // three times as much: +2
        assertEquals(2, BankruptcyMath.scale(500, 20, 2), 1e-9);  // capped
        assertEquals(0, BankruptcyMath.scale(100, 0, 2), 1e-9);   // disabled
    }

    @Test
    void newPlayersGetLessThanTheBaseVeteransMore() {
        assertEquals(0.5, BankruptcyMath.factor(0, 0.5), 1e-9);   // new player
        assertEquals(1, BankruptcyMath.factor(1, 0.5), 1e-9);     // reference hours: the base values
        assertEquals(3, BankruptcyMath.factor(2, 0.5), 1e-9);     // capped scale
        assertEquals(1800, BankruptcyMath.scaledInitialDebt(3600, 0.5));
        assertEquals(3600, BankruptcyMath.scaledInitialDebt(3600, 1));
        assertEquals(10800, BankruptcyMath.scaledInitialDebt(3600, 3));
        assertEquals(3, BankruptcyMath.scaledSpeed(4, 0.5));
        assertEquals(4, BankruptcyMath.scaledSpeed(4, 1));
        assertEquals(7, BankruptcyMath.scaledSpeed(4, 3));
        assertEquals(1, BankruptcyMath.scaledSpeed(1, 0.1));
    }

    @Test
    void healthMalusAlwaysLeavesOneHeart() {
        // 20 base, -10 for the low time: the full malus fits until 2 hp are left
        assertEquals(-6, BankruptcyMath.healthMalus(-6, 10, 2));
        assertEquals(-8, BankruptcyMath.healthMalus(-16, 10, 2));
        // Armor giving 8 more hearts lets more of the malus through
        assertEquals(-16, BankruptcyMath.healthMalus(-16, 26, 2));
        // Already under the floor: the malus takes nothing more
        assertEquals(0, BankruptcyMath.healthMalus(-16, 1, 2));
    }
}
