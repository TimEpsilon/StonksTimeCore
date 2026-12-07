package com.github.timepsilon.utils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Pure time/money formatting helpers with no NeoForge or config dependencies.
 * Safe to use from unit tests and database code without loading {@link TimeUtils}.
 */
public final class TimeCore {

    private TimeCore() {}

    public static String secondsToTime(int seconds) {
        long abs = Math.abs((long) seconds);
        long h = abs / 3600;
        long m = (abs % 3600) / 60;
        long s = abs % 60;
        return String.format("%s%d:%02d:%02d", seconds < 0 ? "-" : "", h, m, s);
    }

    public static String formatMoney(int amount) {
        long abs = Math.abs((long) amount);
        String sign = amount < 0 ? "-" : "";

        if (abs >= 1_000_000_000L) {
            return sign + formatCompactMoney(abs, 1_000_000_000L, "md");
        }
        if (abs >= 1_000_000L) {
            return sign + formatCompactMoney(abs, 1_000_000L, "m");
        }
        if (abs >= 1_000L) {
            return sign + formatCompactMoney(abs, 1_000L, "k");
        }
        return sign + formatMoneyWithSpaces(abs);
    }

    public static Instant getCurrentInstant() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    public static Instant getCurrentSecond() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public static Instant truncateToHour(Instant instant) {
        return instant.truncatedTo(ChronoUnit.HOURS);
    }

    public static Instant getCurrentHourStart() {
        return truncateToHour(getCurrentInstant());
    }

    private static String formatMoneyWithSpaces(long value) {
        String digits = Long.toString(value);
        int firstGroup = digits.length() % 3;
        if (firstGroup == 0) {
            firstGroup = 3;
        }
        StringBuilder out = new StringBuilder(digits.length() + digits.length() / 3);
        out.append(digits, 0, firstGroup);
        for (int i = firstGroup; i < digits.length(); i += 3) {
            out.append(' ').append(digits, i, Math.min(i + 3, digits.length()));
        }
        return out.toString();
    }

    private static String formatCompactMoney(long value, long divisor, String suffix) {
        double compact = (double) value / divisor;
        return String.format(Locale.US, "%.2f", compact) + suffix;
    }
}