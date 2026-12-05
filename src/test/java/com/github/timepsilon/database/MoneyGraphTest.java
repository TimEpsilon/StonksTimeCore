package com.github.timepsilon.database;

import com.github.timepsilon.database.dao.BankDao;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyGraphTest {

    @Test
    void packetKeepsConnectedPlayersOnly() {
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        long first = 1_000;

        List<MoneyGraphSeries> series = MoneyGraphSeries.fromHistory(List.of(
                new BankDao.BucketedBalance(alice, "Alice", first, 100),
                new BankDao.BucketedBalance(bob, "Bob", first, 500),
                new BankDao.BucketedBalance(alice, "Alice", first + 3, 80),
                new BankDao.BucketedBalance(alice, "Alice", first - 1, 1)
        ), Set.of(alice), first, 120);

        assertEquals(1, series.size());
        assertEquals("Alice", series.getFirst().name());
        assertEquals(List.of(0, 3), series.getFirst().buckets());
        assertEquals(List.of(100, 80), series.getFirst().money());
    }
}
