package com.github.timepsilon.debt;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtItemPickerTest {

    /** Prices from 1 to 21600, denser at the bottom like the real SCT values */
    private static List<DebtItemPicker.Candidate> candidates() {
        List<DebtItemPicker.Candidate> list = new ArrayList<>();
        Random random = new Random(1);
        for (int i = 0; i < 400; i++) {
            list.add(new DebtItemPicker.Candidate("item_" + i, (float) Math.pow(21600, random.nextDouble())));
        }
        return list;
    }

    @Test
    void pickedItemsSumToTheTargetWithinTenPercent() {
        List<DebtItemPicker.Candidate> candidates = candidates();
        Map<String, Float> prices = candidates.stream().collect(Collectors.toMap(DebtItemPicker.Candidate::id, DebtItemPicker.Candidate::price));
        for (double target : new double[]{4680, 9000, 15000, 30000}) {
            for (int seed = 0; seed < 20; seed++) {
                List<String> picked = DebtItemPicker.pick(candidates, target, 4, 8, 0.1, new Random(seed));
                assertFalse(picked.isEmpty(), "target " + target);
                assertTrue(picked.size() >= 4 && picked.size() <= 8);
                assertEquals(picked.size(), picked.stream().distinct().count());
                double sum = picked.stream().mapToDouble(prices::get).sum();
                assertEquals(target, sum, target * 0.1);
            }
        }
    }

    @Test
    void valuesAreUnevenlyDistributed() {
        List<DebtItemPicker.Candidate> candidates = candidates();
        Map<String, Float> prices = candidates.stream().collect(Collectors.toMap(DebtItemPicker.Candidate::id, DebtItemPicker.Candidate::price));
        int uneven = 0;
        for (int seed = 0; seed < 50; seed++) {
            List<Float> values = DebtItemPicker.pick(candidates, 9000, 4, 8, 0.1, new Random(seed)).stream().map(prices::get).toList();
            float max = values.stream().max(Float::compare).orElse(0f);
            float min = values.stream().min(Float::compare).orElse(0f);
            if (max / min >= 3) uneven++;
        }
        assertTrue(uneven >= 45, "uneven picks: " + uneven);
    }

    @Test
    void returnsNothingWhenNoCombinationFits() {
        List<DebtItemPicker.Candidate> tiny = List.of(new DebtItemPicker.Candidate("a", 1), new DebtItemPicker.Candidate("b", 2));
        assertTrue(DebtItemPicker.pick(tiny, 100, 4, 8, 0.1, new Random(0)).isEmpty());
        List<DebtItemPicker.Candidate> cheap = new ArrayList<>();
        for (int i = 0; i < 20; i++) cheap.add(new DebtItemPicker.Candidate("c" + i, 1));
        assertTrue(DebtItemPicker.pick(cheap, 100000, 4, 8, 0.1, new Random(0)).isEmpty());
    }
}
