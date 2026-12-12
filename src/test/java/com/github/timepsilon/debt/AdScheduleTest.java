package com.github.timepsilon.debt;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdScheduleTest {

    @Test
    void firstAdComesAfterTheFirstDelay() {
        for (int second = 1; second < AdSchedule.FIRST_AD_DELAY; second++) {
            assertFalse(AdSchedule.isDue(second, 180), "second " + second);
        }
        assertTrue(AdSchedule.isDue(AdSchedule.FIRST_AD_DELAY, 180));
    }

    @Test
    void nextAdsComeEveryInterval() {
        int first = AdSchedule.FIRST_AD_DELAY;
        assertFalse(AdSchedule.isDue(first + 1, 180));
        assertFalse(AdSchedule.isDue(first + 179, 180));
        assertTrue(AdSchedule.isDue(first + 180, 180));
        assertTrue(AdSchedule.isDue(first + 360, 180));
    }

    @Test
    void zeroIntervalTurnsTheAdsOff() {
        for (int second = 0; second < 1000; second++) {
            assertFalse(AdSchedule.isDue(second, 0));
        }
    }
}
