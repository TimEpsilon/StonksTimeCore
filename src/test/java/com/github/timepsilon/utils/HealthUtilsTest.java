package com.github.timepsilon.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HealthUtilsTest {

    @Test
    void maxValueDamageBecomesNaNOnceMultiplied() {
        float multiplied = Float.MAX_VALUE * 1.01f;

        assertTrue(Float.isNaN(multiplied - multiplied * 0.8f));
    }

    @Test
    void lethalDamageStaysFiniteOnceMultiplied() {
        float multiplied = HealthUtils.LETHAL_DAMAGE * 1000f;

        assertTrue(Float.isFinite(multiplied - multiplied * 0.8f));
    }

    @Test
    void replacesOnlyNaN() {
        assertEquals(20f, HealthUtils.replaceNaN(Float.NaN, 20f));
        assertEquals(5f, HealthUtils.replaceNaN(5f, 20f));
        assertEquals(0f, HealthUtils.replaceNaN(0f, 20f));
    }
}
