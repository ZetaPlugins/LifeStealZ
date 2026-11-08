package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.storage.jdbc.Database;
import com.zetaplugins.lifestealz.storage.jdbc.JdbcPlayerRepository;
import com.zetaplugins.lifestealz.storage.jdbc.SchemaMigrator;

import java.util.logging.Logger;

public final class Storage implements AutoCloseable {
    private final Database database;
    private final PlayerStore players;

    private Storage(Database database, PlayerStore players) {
        this.database = database;
        this.players = players;
    }

    /**
     * Connects and migrates.
     *
     * @throws StorageException if the database can't be reached or migrated
     */
    public static Storage open(StorageSettings settings, Logger logger) {
        Database database = Database.open(settings);
        try {
            new SchemaMigrator(database, logger).migrate();
            return new Storage(database, new PlayerStore(new JdbcPlayerRepository(database), logger));
        } catch (RuntimeException e) {
            database.close();
            throw e;
        }
    }

    public PlayerStore players() {
        return players;
    }

    /** Writes pending changes, then disconnects. */
    @Override
    public void close() {
        try {
            players.close();
        } finally {
            database.close();
        }
    }
}
