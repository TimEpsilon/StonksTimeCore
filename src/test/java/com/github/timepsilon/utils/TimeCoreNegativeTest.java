package com.github.timepsilon.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeCoreNegativeTest {

    @Test
    void negativeTimesKeepASingleSign() {
        assertEquals("0:00:00", TimeCore.secondsToTime(0));
        assertEquals("1:00:00", TimeCore.secondsToTime(3600));
        assertEquals("-1:00:00", TimeCore.secondsToTime(-3600));
        assertEquals("-1:00:01", TimeCore.secondsToTime(-3601));
        assertEquals("-0:00:05", TimeCore.secondsToTime(-5));
    }
}
