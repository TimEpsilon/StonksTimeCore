package com.github.timepsilon.database;

import com.github.timepsilon.database.dao.BankDao;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Balance line of one player in the money graph of the player list.
 *
 * @param buckets bucket offsets from the first bucket of the graph, ascending
 * @param money   balance at each bucket
 */
public record MoneyGraphSeries(String name, List<Integer> buckets, List<Integer> money) {

    /**
     * Keeps the connected players only, one series per player, in order of first appearance.
     *
     * @param firstBucket index of the first bucket of the graph, counted in buckets since the epoch
     * @param bucketCount number of buckets in the graph
     */
    public static List<MoneyGraphSeries> fromHistory(List<BankDao.BucketedBalance> history, Set<UUID> connected, long firstBucket, int bucketCount) {
        Map<UUID, String> names = new LinkedHashMap<>();
        Map<UUID, List<Integer>> buckets = new LinkedHashMap<>();
        Map<UUID, List<Integer>> money = new LinkedHashMap<>();

        for (BankDao.BucketedBalance point : history) {
            if (!connected.contains(point.player())) continue;
            long offset = point.bucket() - firstBucket;
            if (offset < 0 || offset >= bucketCount) continue;

            names.put(point.player(), point.username());
            buckets.computeIfAbsent(point.player(), k -> new ArrayList<>()).add((int) offset);
            money.computeIfAbsent(point.player(), k -> new ArrayList<>()).add(point.money());
        }

        List<MoneyGraphSeries> series = new ArrayList<>();
        for (UUID player : names.keySet()) {
            series.add(new MoneyGraphSeries(names.get(player), buckets.get(player), money.get(player)));
        }
        return series;
    }
}
