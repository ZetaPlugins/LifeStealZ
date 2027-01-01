package com.zetaplugins.lifestealz.storage.jdbc;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.storage.PlayerRepository;
import com.zetaplugins.lifestealz.storage.StorageException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public final class JdbcPlayerRepository implements PlayerRepository {
    private static final String SELECT = "SELECT uuid, name, maxhp, hasbeenRevived, firstJoin, eliminatedAt FROM hearts";

    private final Database database;
    private final String upsert;

    public JdbcPlayerRepository(Database database) {
        this.database = database;
        this.upsert = database.dialect().upsert();
    }

    @Override
    public Optional<PlayerRecord> find(UUID id) {
        return queryOne(SELECT + " WHERE uuid = ?", id.toString());
    }

    @Override
    public List<PlayerRecord> findByName(String name) {
        String sql = SELECT + " WHERE LOWER(name) = LOWER(?)";
        List<PlayerRecord> result = new ArrayList<>();
        try (Connection c = database.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new StorageException("Query failed: " + sql, e);
        }
        return result;
    }

    @Override
    public void save(PlayerRecord record) {
        try (Connection c = database.connection(); PreparedStatement ps = c.prepareStatement(upsert)) {
            bind(ps, record);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Failed to save player " + record.id(), e);
        }
    }

    @Override
    public void saveAll(Collection<PlayerRecord> records) {
        if (records.isEmpty()) return;
        try (Connection c = database.connection()) {
            boolean autoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(upsert)) {
                int batched = 0;
                for (PlayerRecord record : records) {
                    bind(ps, record);
                    ps.addBatch();
                    if (++batched % 500 == 0) ps.executeBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new StorageException("Failed to save " + records.size() + " players", e);
        }
    }

    @Override
    public List<String> names() {
        List<String> names = new ArrayList<>();
        query("SELECT name FROM hearts", rs -> names.add(rs.getString(1)));
        return names;
    }

    @Override
    public List<PlayerRecord> eliminated() {
        List<PlayerRecord> result = new ArrayList<>();
        query(SELECT + " WHERE maxhp <= 0", rs -> result.add(map(rs)));
        return result;
    }

    @Override
    public int reviveAll(RevivePolicy policy) {
        String sql = "UPDATE hearts SET maxhp = ?, hasbeenRevived = hasbeenRevived + 1, eliminatedAt = 0 WHERE maxhp <= 0"
                + (policy.isUnlimited() ? "" : " AND hasbeenRevived < ?");
        try (Connection c = database.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDouble(1, policy.reviveHealth().points());
            if (!policy.isUnlimited()) ps.setInt(2, policy.maxRevives());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Failed to revive players", e);
        }
    }

    @Override
    public void forEach(Consumer<PlayerRecord> action) {
        query(SELECT, rs -> action.accept(map(rs)));
    }

    @Override
    public int count() {
        int[] count = {0};
        query("SELECT COUNT(*) FROM hearts", rs -> count[0] = rs.getInt(1));
        return count[0];
    }

    @Override
    public void deleteAll() {
        try (Connection c = database.connection(); PreparedStatement ps = c.prepareStatement("DELETE FROM hearts")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Failed to delete player data", e);
        }
    }

    private Optional<PlayerRecord> queryOne(String sql, String param) {
        try (Connection c = database.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Query failed: " + sql, e);
        }
    }

    @FunctionalInterface
    private interface RowHandler {
        void handle(ResultSet rs) throws SQLException;
    }

    private void query(String sql, RowHandler handler) {
        try (Connection c = database.connection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) handler.handle(rs);
        } catch (SQLException e) {
            throw new StorageException("Query failed: " + sql, e);
        }
    }

    private static void bind(PreparedStatement ps, PlayerRecord r) throws SQLException {
        ps.setString(1, r.id().toString());
        ps.setString(2, r.name());
        ps.setDouble(3, r.maxHealth().points());
        ps.setInt(4, r.timesRevived());
        ps.setLong(5, r.firstJoin().toEpochMilli());
        ps.setLong(6, r.eliminatedAt().toEpochMilli());
    }

    /** Maps a row, tolerating v2 quirks: fractional/negative maxhp and missing firstJoin (0). */
    static PlayerRecord map(ResultSet rs) throws SQLException {
        int points = (int) Math.max(0, Math.round(rs.getDouble("maxhp")));
        return new PlayerRecord(
                UUID.fromString(rs.getString("uuid")),
                rs.getString("name"),
                Health.ofPoints(points),
                Math.max(0, rs.getInt("hasbeenRevived")),
                Instant.ofEpochMilli(rs.getLong("firstJoin")),
                Instant.ofEpochMilli(rs.getLong("eliminatedAt"))
        );
    }
}
