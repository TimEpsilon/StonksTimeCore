package com.github.timepsilon.debt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Picks the items to bring for a debt: between {@code minItems} and {@code maxItems} items whose
 * prices sum up to the target, unevenly distributed (some expensive, some cheap).
 * Kept free of Minecraft classes so it can be unit tested.
 */
public final class DebtItemPicker {

    public record Candidate(String id, float price) {}

    private static final int ATTEMPTS = 300;

    private DebtItemPicker() {}

    /**
     * @param tolerance maximum relative error of the sum, 0.1 for 10%
     * @return the ids of the picked items, or an empty list if no combination fits
     */
    public static List<String> pick(List<Candidate> candidates, double target, int minItems, int maxItems, double tolerance, Random random) {
        List<Candidate> sorted = candidates.stream()
                .filter(c -> c.price() > 0)
                .sorted(Comparator.comparingDouble(Candidate::price))
                .toList();
        if (sorted.size() < minItems || target <= 0) return List.of();

        List<String> best = List.of();
        double bestError = Double.MAX_VALUE;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            int count = minItems + random.nextInt(Math.min(maxItems, sorted.size()) - minItems + 1);
            List<Candidate> picked = tryPick(sorted, target, count, random);
            if (picked == null) continue;

            double sum = picked.stream().mapToDouble(Candidate::price).sum();
            double error = Math.abs(sum - target) / target;
            if (error < bestError) {
                bestError = error;
                best = picked.stream().map(Candidate::id).toList();
            }
            if (error <= tolerance && attempt >= 20) break; // a few more tries for the variety, then stop
        }
        return bestError <= tolerance ? best : List.of();
    }

    private static List<Candidate> tryPick(List<Candidate> sorted, double target, int count, Random random) {
        // Skewed weights: a few big shares and some small ones
        double[] weights = new double[count];
        double total = 0;
        for (int i = 0; i < count; i++) {
            double r = random.nextDouble();
            weights[i] = r * r * r + 0.03;
            total += weights[i];
        }
        java.util.Arrays.sort(weights);

        List<Candidate> picked = new ArrayList<>();
        double sum = 0;
        for (int i = count - 1; i >= 0; i--) { // the biggest share first
            double wanted = i == 0 ? target - sum : target * weights[i] / total;
            if (wanted <= 0) return null;
            Candidate candidate = closest(sorted, wanted, picked, random);
            if (candidate == null) return null;
            picked.add(candidate);
            sum += candidate.price();
        }
        return picked;
    }

    /** One of the few unused candidates the closest to the wanted price */
    private static Candidate closest(List<Candidate> sorted, double wanted, List<Candidate> used, Random random) {
        int low = 0;
        int high = sorted.size() - 1;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (sorted.get(mid).price() < wanted) low = mid + 1;
            else high = mid;
        }
        List<Candidate> near = new ArrayList<>();
        for (int offset = 0; offset < sorted.size() && near.size() < 3; offset++) {
            for (int index : new int[]{low - offset, low + offset}) {
                if (offset == 0 && index != low) continue;
                if (index < 0 || index >= sorted.size()) continue;
                Candidate c = sorted.get(index);
                if (!used.contains(c) && !near.contains(c)) near.add(c);
            }
        }
        if (near.isEmpty()) return null;
        // Some randomness among the neighbours, for the variety
        return near.stream()
                .min(Comparator.comparingDouble(c -> Math.abs(c.price() - wanted) * (0.8 + 0.4 * random.nextDouble())))
                .orElse(null);
    }
}
