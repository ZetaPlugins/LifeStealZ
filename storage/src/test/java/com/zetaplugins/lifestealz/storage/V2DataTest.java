package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.storage.csv.PlayerCsv;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

/** Data from v2 has three counters that v3 doesn't use. */
class V2DataTest {
    private static final UUID OLD = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID NEW = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @TempDir
    Path folder;

    @ParameterizedTest
    @ValueSource(strings = {
            "uuid TEXT PRIMARY KEY, name TEXT, maxhp REAL, hasbeenRevived INTEGER, craftedHearts INTEGER, "
                    + "craftedRevives INTEGER, killedOtherPlayers INTEGER, firstJoin INTEGER",
            "uuid CHAR(36) PRIMARY KEY, name VARCHAR(64) NOT NULL, maxhp FLOAT NOT NULL DEFAULT 20.0, "
                    + "hasbeenRevived SMALLINT NOT NULL DEFAULT 0, craftedHearts SMALLINT UNSIGNED NOT NULL DEFAULT 0, "
                    + "craftedRevives SMALLINT UNSIGNED NOT NULL DEFAULT 0, "
                    + "killedOtherPlayers MEDIUMINT UNSIGNED NOT NULL DEFAULT 0, firstJoin BIGINT UNSIGNED NOT NULL"
    })
    void adoptsV2DatabaseAndKeepsItsUnusedColumns(String columns) throws Exception {
        Path file = folder.resolve("userData.db");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE hearts (" + columns + ")");
            s.executeUpdate("INSERT INTO hearts VALUES ('" + OLD + "', 'Old', 14.0, 2, 3, 4, 5, 1000)");
        }

        Storage storage = Storage.open(StorageSettings.sqlite(file), Logger.getLogger("test"));
        PlayerStore players = storage.players();
        assertThat(players.find(OLD).join()).contains(
                new PlayerRecord(OLD, "Old", Health.ofHearts(7), 2, Instant.ofEpochMilli(1000)));
        players.modify(OLD, r -> r.withMaxHealth(Health.ofHearts(6))).join();
        players.openSession(NEW, "New", () -> PlayerRecord.create(NEW, "New", Health.ofHearts(10), Instant.ofEpochMilli(2000))).join();
        storage.close();

        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM hearts ORDER BY uuid")) {
            rs.next();
            assertThat(rs.getDouble("maxhp")).isEqualTo(12);
            assertThat(rs.getInt("killedOtherPlayers")).isEqualTo(5);
            rs.next();
            assertThat(rs.getString("name")).isEqualTo("New");
            assertThat(rs.getLong("firstJoin")).isEqualTo(2000);
        }
    }

    @Test
    void readsAndWritesTheV2CsvFormat() {
        PlayerRecord record = PlayerCsv.parse(OLD + ",Old,14.0,2,3,4,5,1000");

        assertThat(record).isEqualTo(new PlayerRecord(OLD, "Old", Health.ofHearts(7), 2, Instant.ofEpochMilli(1000)));
        assertThat(PlayerCsv.format(record)).isEqualTo(OLD + ",Old,14.0,2,0,0,0,1000");
        assertThat(PlayerCsv.parse(PlayerCsv.format(record))).isEqualTo(record);
    }

    @Test
    void csvKeepsTheEliminationTime() {
        PlayerRecord record = new PlayerRecord(OLD, "Old", Health.ZERO, 2, Instant.ofEpochMilli(1000), Instant.ofEpochMilli(5000));

        assertThat(PlayerCsv.format(record)).isEqualTo(OLD + ",Old,0.0,2,0,0,0,1000,5000");
        assertThat(PlayerCsv.parse(PlayerCsv.format(record))).isEqualTo(record);
    }
}
