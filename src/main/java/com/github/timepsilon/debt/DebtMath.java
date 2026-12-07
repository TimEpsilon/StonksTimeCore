package com.github.timepsilon.debt;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Pure maths of the bankruptcy debt, kept free of Minecraft classes so it can be unit tested.
 */
public final class DebtMath {

    /** Two snapshots further apart than this mean the player was offline in between */
    public static final int MAX_SNAPSHOT_GAP_SECONDS = 10;
    /** Each completed ritual removes this share of the SCT transactions */
    public static final double SCT_PENALTY_PER_BANKRUPTCY = 0.1;

    private DebtMath() {}

    /**
     * Time spent online while bankrupt.
     *
     * @param snapshots the times of the balance snapshots, oldest first, starting with the last snapshot
     *                  where the player still had money (the moment they went bankrupt)
     * @return the sum of the intervals between two consecutive snapshots that are at most
     * {@link #MAX_SNAPSHOT_GAP_SECONDS} apart, rounded to the second. Longer gaps are offline time
     */
    public static long onlineSeconds(List<Instant> snapshots) {
        long millis = 0;
        for (int i = 1; i < snapshots.size(); i++) {
            Duration gap = Duration.between(snapshots.get(i - 1), snapshots.get(i));
            if (gap.isNegative() || gap.compareTo(Duration.ofSeconds(MAX_SNAPSHOT_GAP_SECONDS)) > 0) continue;
            millis += gap.toMillis();
        }
        return Math.round(millis / 1000.0);
    }

    /**
     * @param bankruptSeconds the time spent online while bankrupt
     * @param flatSeconds     flat time added to the debt
     * @param interest        interest rate, 0.3 for +30%
     * @return the time to pay back, in seconds
     */
    public static long effectiveDebt(long bankruptSeconds, long flatSeconds, double interest) {
        return Math.round((bankruptSeconds + flatSeconds) * (1 + interest));
    }

    /** @return the change of the SCT factor of a player who completed the ritual {@code count} times, between -1 and 0 */
    public static double sctModifier(int count) {
        return -Math.min(1.0, Math.max(0, count) * SCT_PENALTY_PER_BANKRUPTCY);
    }

    /** The ritual no longer works once the SCT transactions are at -100% */
    public static boolean canStartRitual(int count) {
        return sctModifier(count) > -1.0;
    }
}
