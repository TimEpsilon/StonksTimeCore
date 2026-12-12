package com.github.timepsilon.debt;

/** When the fake ads show up, kept apart from Minecraft so it can be unit tested */
public final class AdSchedule {

    /** The first ad shows up this many seconds after going bankrupt */
    public static final int FIRST_AD_DELAY = 20;
    /** Seconds of "Ad in X s" above the timer before an ad shows up */
    public static final int AD_COUNTDOWN = 10;

    private AdSchedule() {}

    /** Whether an ad is due after the given seconds spent bankrupt. An interval of 0 or less turns the ads off */
    public static boolean isDue(int second, int interval) {
        if (interval <= 0 || second < FIRST_AD_DELAY) return false;
        return (second - FIRST_AD_DELAY) % interval == 0;
    }
}
