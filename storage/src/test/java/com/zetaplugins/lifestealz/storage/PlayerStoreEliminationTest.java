package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.EliminationTimer;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerStoreEliminationTest {
    private static final Instant NOW = Instant.parse("2026-01-10T00:00:00Z");
    private static final Instant LONG_AGO = NOW.minus(Duration.ofDays(8));
    private static final Instant RECENTLY = NOW.minus(Duration.ofDays(1));
    private static final EliminationTimer WEEK = new EliminationTimer(Duration.ofDays(7), Health.ofHearts(3));

    @TempDir
    Path folder;
    private Storage storage;
    private PlayerStore players;

    @BeforeEach
    void open() {
        storage = Storage.open(StorageSettings.sqlite(folder.resolve("test.db")), Logger.getLogger("test"));
        players = storage.players();
    }

    @AfterEach
    void close() {
        storage.close();
    }

    private UUID join(String name) {
        UUID id = UUID.randomUUID();
        players.openSession(id, name, () -> PlayerRecord.create(id, name, Health.ofHearts(10), LONG_AGO)).join();
        return id;
    }

    private UUID offline(String name, Instant eliminatedAt) {
        UUID id = join(name);
        players.update(id, r -> r.eliminated(eliminatedAt));
        players.closeSession(id).join();
        return id;
    }

    private PlayerRecord get(UUID id) {
        return players.find(id).join().orElseThrow();
    }

    @Test
    void endsEliminationsOfOnlineAndOfflinePlayers() {
        UUID playing = join("Playing");
        UUID spectating = join("Spectating");
        players.update(spectating, r -> r.eliminated(LONG_AGO));
        UUID over = offline("Over", LONG_AGO);
        UUID recent = offline("Recent", RECENTLY);

        var changed = players.modifyEliminated(r -> WEEK.apply(r, NOW)).join();

        assertThat(changed).extracting(PlayerRecord::id).containsExactlyInAnyOrder(spectating, over);
        assertThat(players.session(spectating).orElseThrow().maxHealth()).isEqualTo(Health.ofHearts(3));
        assertThat(get(over).maxHealth()).isEqualTo(Health.ofHearts(3));
        assertThat(get(recent).eliminatedAt()).isEqualTo(RECENTLY);
        assertThat(get(playing).maxHealth()).isEqualTo(Health.ofHearts(10));
    }

    @Test
    void onlyPassesOnEliminatedPlayers() {
        join("Playing");
        assertThat(players.modifyEliminated(r -> r.withName("changed")).join()).isEmpty();
    }

    @Test
    void startsAndStoresAnUnknownTime() {
        UUID id = offline("Old", Instant.EPOCH);

        players.modifyEliminated(r -> WEEK.apply(r, NOW)).join();

        assertThat(get(id).isEliminated()).isTrue();
        assertThat(get(id).eliminatedAt()).isEqualTo(NOW);
    }

    @Test
    void revivingEveryoneClearsTheTime() throws Exception {
        UUID id = offline("Gone", RECENTLY);
        players.reviveAll(RevivePolicy.unlimited(Health.ofHearts(1))).join();

        assertThat(get(id).isEliminationTimeKnown()).isFalse();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("test.db"));
             Statement s = c.createStatement(); var rs = s.executeQuery("SELECT eliminatedAt FROM hearts")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getLong(1)).isZero();
        }
    }

    @Test
    void addsTheColumnToAnExistingV3Database() throws Exception {
        UUID id = UUID.randomUUID();
        Path file = folder.resolve("v1.db");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE hearts (uuid CHAR(36) PRIMARY KEY, name VARCHAR(64) NOT NULL, maxhp FLOAT NOT NULL, "
                    + "hasbeenRevived SMALLINT NOT NULL DEFAULT 0, firstJoin BIGINT NOT NULL)");
            s.executeUpdate("INSERT INTO hearts VALUES ('" + id + "', 'Old', 0, 1, 1000)");
            s.executeUpdate("CREATE TABLE lifestealz_schema (version INT NOT NULL)");
            s.executeUpdate("INSERT INTO lifestealz_schema VALUES (1)");
        }
        Storage migrated = Storage.open(StorageSettings.sqlite(file), Logger.getLogger("test"));
        try {
            assertThat(migrated.players().find(id).join()).contains(
                    new PlayerRecord(id, "Old", Health.ZERO, 1, Instant.ofEpochMilli(1000)));
        } finally {
            migrated.close();
        }
    }
}
