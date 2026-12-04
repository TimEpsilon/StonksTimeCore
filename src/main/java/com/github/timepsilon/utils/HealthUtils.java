package com.github.timepsilon.utils;

public final class HealthUtils {

    /**
     * Damage used to kill a player. Do not use {@link Float#MAX_VALUE}: any damage multiplier turns it into
     * infinity, then the armor computation does infinity - infinity and the health of the player becomes NaN.
     * A NaN health never compares as dead and is saved with the player.
     */
    public static final float LETHAL_DAMAGE = 1_000_000_000f;

    private HealthUtils() {}

    /** @return {@code value}, or {@code fallback} if the value is NaN */
    public static float replaceNaN(float value, float fallback) {
        return Float.isNaN(value) ? fallback : value;
    }
}
