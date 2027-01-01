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

class PlayerStoreLookupTest {
    @TempDir
    Path folder;
    private Storage storage;
    private PlayerStore players;
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    @BeforeEach
    void open() {
        storage = Storage.open(StorageSettings.sqlite(folder.resolve("test.db")), Logger.getLogger("test"));
        players = storage.players();
    }

    @AfterEach
    void close() {
        storage.close();
    }

    private void join(UUID id, String name) {
        players.openSession(id, name, () -> PlayerRecord.create(id, name, Health.ofHearts(10), Instant.now())).join();
    }

    private void visit(UUID id, String name) {
        join(id, name);
        players.closeSession(id).join();
    }

    private List<UUID> lookup(String nameOrId) {
        return players.lookup(nameOrId).join().stream().map(PlayerRecord::id).toList();
    }

    @Test
    void findsASinglePlayerIgnoringCase() {
        visit(first, "Alice");

        assertThat(lookup("aLICE")).containsExactly(first);
        assertThat(lookup("Bob")).isEmpty();
    }

    @Test
    void reportsEveryOfflinePlayerWithAReusedName() {
        visit(first, "Alice");
        visit(second, "Alice");

        assertThat(lookup("Alice")).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void prefersTheOnlinePlayer() {
        visit(first, "Alice");
        join(second, "Alice");

        assertThat(lookup("Alice")).containsExactly(second);
    }

    @Test
    void isNoLongerAmbiguousOnceTheRenamedPlayerJoins() {
        visit(first, "Alice");
        visit(second, "Alice");
        visit(first, "Bob");

        assertThat(lookup("Alice")).containsExactly(second);
        assertThat(lookup("Bob")).containsExactly(first);
    }

    @Test
    void findsPlayersByIdOnlineOrOffline() {
        visit(first, "Alice");
        join(second, "Alice");

        assertThat(lookup(first.toString())).containsExactly(first);
        assertThat(lookup(second.toString())).containsExactly(second);
        assertThat(lookup(UUID.randomUUID().toString())).isEmpty();
    }
}
