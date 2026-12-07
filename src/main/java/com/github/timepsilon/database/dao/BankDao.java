package com.github.timepsilon.database.dao;

import com.github.timepsilon.Core;
import com.github.timepsilon.database.SqliteHelper;
import com.github.timepsilon.database.entity.BalanceHistoryPoint;
import com.github.timepsilon.database.entity.BankEntry;
import com.github.timepsilon.database.pending.PendingWriteQueue;
import com.github.timepsilon.database.pending.PendingWritesStore;

import javax.annotation.Nullable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class BankDao {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS banks (
                player TEXT NOT NULL,
                username TEXT NOT NULL,
                time TEXT NOT NULL,
                money INTEGER NOT NULL,
                PRIMARY KEY (player, time)
            )
            """;

    private static final String UPSERT = """
            INSERT INTO banks
            (player, username, time, money)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (player, time)
            DO UPDATE SET
            money = excluded.money,
            username = excluded.username
            """;

    private static final String FETCH_HISTORY = """
            SELECT username, time, money
            FROM banks
            WHERE time >= ?
            ORDER BY time ASC
            LIMIT ?
            """;

    private static final String CREATE_TIME_INDEX = "CREATE INDEX IF NOT EXISTS banks_time ON banks (time)";

    /**
     * Last balance of each player in each time bucket. SQLite returns the other columns from the row
     * holding MAX(time), so each bucket keeps the most recent snapshot.
     */
    private static final String FETCH_BUCKETED_HISTORY = """
            SELECT player, username, money,
                   CAST(strftime('%s', time) AS INTEGER) / ? AS bucket,
                   MAX(time)
            FROM banks
            WHERE time >= ?
            GROUP BY player, bucket
            ORDER BY bucket ASC
            """;

    /** Timestamps are fixed-width ISO text, so the text order is the chronological order */
    private static final String FETCH_SINCE_LAST_POSITIVE = """
            SELECT time
            FROM banks
            WHERE player = ?
              AND time >= COALESCE((SELECT MAX(time) FROM banks WHERE player = ? AND money > 0), '')
            ORDER BY time ASC
            """;

    private final PendingWriteQueue<BankEntry> pending = PendingWritesStore.get().banks();

    private @Nullable Connection connection;
    private @Nullable PreparedStatement upsertStatement;
    private @Nullable ConnectionSupplier connectionSupplier;

    public void connect() {
        connect(connectionSupplier);
    }

    public void connect(ConnectionSupplier supplier) {
        connectionSupplier = supplier;
        try {
            if (connection != null && !connection.isClosed()) return;
            connection = supplier.get();
            Core.LOGGER.debug("Connected to SQLite (table={}).", BankEntry.TABLE_NAME);
            createTable();
            tryFlushPending();
        } catch (SQLException e) {
            Core.LOGGER.error("Error loading bank accounts database!", e);
            disconnect();
        }
    }

    public void createTable() {
        if (connection == null) return;
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(CREATE_TABLE);
            stmt.execute(CREATE_TIME_INDEX);
            upsertStatement = connection.prepareStatement(UPSERT);
        } catch (Exception e) {
            Core.LOGGER.error("Error creating bank accounts table", e);
            disconnect();
        }
    }

    public void upsertAll(Collection<BankEntry> entries) {
        if (entries.isEmpty()) return;
        ensureConnected();
        if (!isReady()) {
            pending.enqueueAll(entries);
            Core.LOGGER.debug(
                    "Pending write enqueued (no connection): table={}, batch={}, queueSize={}",
                    BankEntry.TABLE_NAME, entries.size(), pending.size()
            );
            PendingWritesStore.get().persistToDisk();
            return;
        }
        if (!executeBatch(entries)) {
            pending.enqueueAll(entries);
            Core.LOGGER.debug(
                    "Pending write enqueued (write failed): table={}, batch={}, queueSize={}",
                    BankEntry.TABLE_NAME, entries.size(), pending.size()
            );
        }
    }

    public List<BalanceHistoryPoint> fetchPlayerBalanceHistory(Instant since, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        ensureConnected();
        if (connection == null) {
            return List.of();
        }
        try (PreparedStatement statement = connection.prepareStatement(FETCH_HISTORY)) {
            statement.setString(1, SqliteHelper.toIso(since));
            statement.setInt(2, limit);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<BalanceHistoryPoint> points = new ArrayList<>();
                while (resultSet.next()) {
                    points.add(new BalanceHistoryPoint(
                            resultSet.getString("username"),
                            Instant.parse(resultSet.getString("time")),
                            resultSet.getInt("money")
                    ));
                }
                return List.copyOf(points);
            }
        } catch (SQLException e) {
            Core.LOGGER.error("Failed to fetch bank balance history", e);
            if (SqliteHelper.isConnectionError(e)) {
                disconnect();
            }
            return List.of();
        }
    }

    /**
     * @param bucketSeconds width of a bucket, in seconds
     * @return the last balance of each player in each bucket since {@code since}, oldest first
     */
    public List<BucketedBalance> fetchBucketedBalanceHistory(Instant since, int bucketSeconds) {
        ensureConnected();
        if (connection == null) {
            return List.of();
        }
        try (PreparedStatement statement = connection.prepareStatement(FETCH_BUCKETED_HISTORY)) {
            statement.setInt(1, bucketSeconds);
            statement.setString(2, SqliteHelper.toIso(since));
            try (ResultSet resultSet = statement.executeQuery()) {
                List<BucketedBalance> points = new ArrayList<>();
                while (resultSet.next()) {
                    points.add(new BucketedBalance(
                            UUID.fromString(resultSet.getString("player")),
                            resultSet.getString("username"),
                            resultSet.getLong("bucket"),
                            resultSet.getInt("money")
                    ));
                }
                return List.copyOf(points);
            }
        } catch (SQLException | IllegalArgumentException e) {
            Core.LOGGER.error("Failed to fetch bucketed bank balance history", e);
            if (e instanceof SQLException sql && SqliteHelper.isConnectionError(sql)) {
                disconnect();
            }
            return List.of();
        }
    }

    /**
     * The snapshots of a player since the last one where they still had money, which is the moment they went
     * bankrupt. Snapshots are only taken while the player is online, so holes between them are offline time.
     *
     * @return the times of the snapshots, oldest first, starting with the last one with money if there is one
     */
    public List<Instant> fetchSnapshotsSinceLastPositive(UUID player) {
        ensureConnected();
        if (connection == null) {
            return List.of();
        }
        try (PreparedStatement statement = connection.prepareStatement(FETCH_SINCE_LAST_POSITIVE)) {
            statement.setString(1, player.toString());
            statement.setString(2, player.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Instant> times = new ArrayList<>();
                while (resultSet.next()) {
                    times.add(Instant.parse(resultSet.getString("time")));
                }
                return times;
            }
        } catch (SQLException | RuntimeException e) {
            Core.LOGGER.error("Failed to fetch the snapshots since the last positive balance", e);
            if (e instanceof SQLException sql && SqliteHelper.isConnectionError(sql)) {
                disconnect();
            }
            return List.of();
        }
    }

    /** @param bucket index of the bucket, counted in buckets since the epoch */
    public record BucketedBalance(UUID player, String username, long bucket, int money) {}

    public boolean tryFlushPending() {
        if (pending.isEmpty()) return true;
        ensureConnected();
        if (!isReady()) return false;

        List<BankEntry> toFlush = pending.drainAll();
        Core.LOGGER.info("Flushing {} pending bank write(s).", toFlush.size());
        if (executeBatch(toFlush)) {
            PendingWritesStore.get().persistToDisk();
            return true;
        }
        pending.enqueueAll(toFlush);
        PendingWritesStore.get().persistToDisk();
        return false;
    }

    public void flushAndClose() {
        tryFlushPending();
        try {
            if (upsertStatement != null) {
                int[] results = upsertStatement.executeBatch();
                Core.LOGGER.debug(
                        "SQL batch flushed on close: table={}, count={}",
                        BankEntry.TABLE_NAME, results.length
                );
                upsertStatement.clearBatch();
            }
        } catch (SQLException e) {
            Core.LOGGER.error("Failed to flush banks to database!", e);
        }
        disconnect();
    }

    private void ensureConnected() {
        if (isReady()) {
            try {
                if (connection.isClosed()) {
                    disconnect();
                }
            } catch (SQLException e) {
                disconnect();
            }
        }
        if (!isReady()) {
            connect(connectionSupplier);
        }
    }

    private boolean isReady() {
        return connection != null && upsertStatement != null;
    }

    private boolean executeBatch(Collection<BankEntry> entries) {
        if (upsertStatement == null) return false;
        try {
            for (BankEntry entry : entries) {
                Core.LOGGER.debug(
                        "SQL upsert batch: table={}, player={}, username={}, time={}, money={}",
                        BankEntry.TABLE_NAME, entry.player(), entry.username(), entry.time(), entry.money()
                );
                entry.bindTo(upsertStatement);
                upsertStatement.addBatch();
            }
            int[] results = upsertStatement.executeBatch();
            Core.LOGGER.debug(
                    "SQL batch executed: table={}, count={}",
                    BankEntry.TABLE_NAME, results.length
            );
            upsertStatement.clearBatch();
            return true;
        } catch (SQLException e) {
            Core.LOGGER.error("Couldn't update banks database: ", e);
            if (SqliteHelper.isConnectionError(e)) {
                Core.LOGGER.warn("SQLite connection lost (table={}), will retry pending writes.", BankEntry.TABLE_NAME);
            }
            disconnect();
            return false;
        }
    }

    private void disconnect() {
        try {
            if (upsertStatement != null) {
                upsertStatement.close();
                upsertStatement = null;
            }
            if (connection != null && !connection.isClosed()) {
                connection.close();
                connection = null;
                Core.LOGGER.debug("Disconnected from SQLite (table={}).", BankEntry.TABLE_NAME);
            }
        } catch (SQLException e) {
            Core.LOGGER.error("Error closing bank accounts database!", e);
        }
    }

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection get() throws SQLException;
    }
}
