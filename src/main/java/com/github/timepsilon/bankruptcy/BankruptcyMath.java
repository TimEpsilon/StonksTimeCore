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

    /**
     * How much harder the bankruptcy is for this player: 0 for a new player, +1 once they have played the reference hours,
     * +2 at three times as much, and so on with the log of the time played, up to the max.
     */
    public static double scale(double hoursPlayed, double referenceHours, double max) {
        if (hoursPlayed <= 0 || referenceHours <= 0 || max <= 0) return 0;
        return Math.min(max, Math.log1p(hoursPlayed / referenceHours) / Math.log(2));
    }

    /** The initial debt grows by the full scale: x2 at scale 1, x3 at scale 2 */
    public static long scaledInitialDebt(long baseDebt, double scale) {
        return Math.round(baseDebt * (1 + scale));
    }

    /** The speed grows by half the scale: x1.5 at scale 1, x2 at scale 2. A whole number, at least 1 */
    public static int scaledSpeed(int baseSpeed, double scale) {
        return (int) Math.max(1, Math.round(baseSpeed * (1 + scale / 2)));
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
