package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerStoreModifyAllTest {
    @TempDir
    Path folder;
    private Storage storage;
    private PlayerStore players;
    private final UUID online = UUID.randomUUID();
    private final UUID offline = UUID.randomUUID();

    @BeforeEach
    void open() {
        storage = Storage.open(StorageSettings.sqlite(folder.resolve("test.db")), Logger.getLogger("test"));
        players = storage.players();
        join(online, "Online");
        join(offline, "Offline");
        players.closeSession(offline).join();
    }

    @AfterEach
    void close() {
        storage.close();
    }

    private void join(UUID id, String name) {
        players.openSession(id, name, () -> PlayerRecord.create(id, name, Health.ofHearts(10), Instant.now())).join();
    }

    @Test
    void changesOnlineAndOfflinePlayers() {
        List<PlayerRecord> changed = players.modifyAll(r -> r.withMaxHealth(Health.ofHearts(5))).join();

        assertThat(changed).extracting(PlayerRecord::id).containsExactlyInAnyOrder(online, offline);
        assertThat(players.session(online).orElseThrow().maxHealth()).isEqualTo(Health.ofHearts(5));
        players.closeSession(online).join();
        assertThat(players.find(online).join().orElseThrow().maxHealth()).isEqualTo(Health.ofHearts(5));
        assertThat(players.find(offline).join().orElseThrow().maxHealth()).isEqualTo(Health.ofHearts(5));
    }

    @Test
    void usesTheSessionAndReportsOnlyChangedPlayers() {
        players.update(online, r -> r.withMaxHealth(Health.ofHearts(3)));

        List<PlayerRecord> changed = players.modifyAll(r ->
                r.maxHealth().equals(Health.ofHearts(3)) ? r.revived(Health.ofHearts(3)) : r).join();

        assertThat(changed).singleElement().satisfies(r -> {
            assertThat(r.id()).isEqualTo(online);
            assertThat(r.timesRevived()).isEqualTo(1);
        });
    }
}
