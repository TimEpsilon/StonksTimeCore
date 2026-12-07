package com.github.timepsilon.bankruptcy;

/**
 * Pure maths of the negative time, kept free of Minecraft classes so it can be unit tested.
 * Amounts are in money units, like the bank account: the time is the amount divided by the time to money factor.
 */
public final class BankruptcyMath {

    private BankruptcyMath() {}

    /**
     * @param debt        the current debt
     * @param initialDebt the debt a player starts with when they go bankrupt: no malus before it is exceeded
     * @param step        a malus is given each time the debt grows by this amount after the initial debt
     * @return how many maluses the player has deserved so far
     */
    public static int malusLevel(long debt, long initialDebt, long step) {
        if (step <= 0 || debt <= initialDebt) return 0;
        return (int) Math.min(Integer.MAX_VALUE, (debt - initialDebt) / step);
    }

    /** @return the amount of the bank account the debt eats up this second */
    public static int repayment(int balance, int debt) {
        return Math.max(0, Math.min(balance, debt));
    }

    /** @return the debt after one second of bankruptcy, the time running faster than usual */
    public static long growth(long debt, int timeToMoney, int speedFactor) {
        return debt + (long) timeToMoney * Math.max(1, speedFactor);
    }

    public static boolean isPermanent(long debt, long limit) {
        return debt >= limit;
    }

    /**
     * The max health malus adds up with the low time hearts and armor or other mods, so it is softened to never take the
     * player under a floor.
     * @param malus         the full malus, negative
     * @param healthWithout the max health of the player without this malus
     * @param floor         the lowest max health the malus may leave
     * @return the malus to apply, between the full malus and 0
     */
    public static double healthMalus(double malus, double healthWithout, double floor) {
        return Math.min(0, Math.max(malus, floor - healthWithout));
    }
}
