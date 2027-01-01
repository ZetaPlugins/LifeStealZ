package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.storage.jdbc.Dialect;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Connection settings, mapped from {@code storage.yml} by the Paper layer.
 *
 * @param sqliteFile database file, only used for {@link Dialect#SQLITE}
 * @param poolSize   max connections for MySQL; SQLite always uses one
 */
public record StorageSettings(
        Dialect dialect,
        Path sqliteFile,
        String host,
        int port,
        String database,
        String username,
        String password,
        int poolSize
) {
    public StorageSettings {
        Objects.requireNonNull(dialect, "dialect");
        if (dialect == Dialect.SQLITE) Objects.requireNonNull(sqliteFile, "sqliteFile");
        if (poolSize < 1) throw new IllegalArgumentException("poolSize must be at least 1");
    }

    public static StorageSettings sqlite(Path file) {
        return new StorageSettings(Dialect.SQLITE, file, null, 0, null, null, null, 1);
    }

    public static StorageSettings server(Dialect dialect, String host, int port, String database,
                                         String username, String password) {
        return new StorageSettings(dialect, null, host, port, database, username, password, 3);
    }

    @Override
    public String toString() {
        return dialect == Dialect.SQLITE
                ? "StorageSettings[SQLITE " + sqliteFile + "]"
                : "StorageSettings[" + dialect + " " + username + "@" + host + ":" + port + "/" + database + "]";
    }
}
