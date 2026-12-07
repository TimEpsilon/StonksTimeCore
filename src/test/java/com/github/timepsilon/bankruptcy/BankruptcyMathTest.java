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
}
