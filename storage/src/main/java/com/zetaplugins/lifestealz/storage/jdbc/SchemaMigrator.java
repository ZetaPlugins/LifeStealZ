package com.zetaplugins.lifestealz.storage.jdbc;

import com.zetaplugins.lifestealz.storage.StorageException;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;

/**
 * Brings the schema up to date with numbered, append-only migrations. The applied version is
 * recorded in {@code lifestealz_schema}. v2 databases (which have no version table) are adopted
 * by migration 1 without losing data.
 */
public final class SchemaMigrator {

    @FunctionalInterface
    interface Migration {
        void apply(Connection connection, Dialect dialect) throws SQLException;
    }

    private static final List<Migration> MIGRATIONS = List.of(
            // 1: v2 schema. Creates the table on fresh installs; on v2 databases only adds what
            //    very old versions lacked. Types are kept exactly as v2 created them.
            //    craftedHearts, craftedRevives and killedOtherPlayers are unused, but v2 needs them to read the table.
            (connection, dialect) -> {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("CREATE TABLE IF NOT EXISTS hearts ("
                            + "uuid CHAR(36) PRIMARY KEY, "
                            + "name VARCHAR(64) NOT NULL, "
                            + "maxhp FLOAT NOT NULL DEFAULT 20.0, "
                            + "hasbeenRevived SMALLINT NOT NULL DEFAULT 0, "
                            + "craftedHearts SMALLINT UNSIGNED NOT NULL DEFAULT 0, "
                            + "craftedRevives SMALLINT UNSIGNED NOT NULL DEFAULT 0, "
                            + "killedOtherPlayers MEDIUMINT UNSIGNED NOT NULL DEFAULT 0, "
                            + "firstJoin BIGINT UNSIGNED NOT NULL)");
                    if (!columnExists(connection, "hearts", "firstJoin")) {
                        statement.executeUpdate("ALTER TABLE hearts ADD COLUMN firstJoin BIGINT DEFAULT 0");
                    }
                }
            },
            // 2: when a player was eliminated. 0 if they aren't or it is unknown, which is also what v2 leaves it at.
            (connection, dialect) -> {
                if (columnExists(connection, "hearts", "eliminatedAt")) return;
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("ALTER TABLE hearts ADD COLUMN eliminatedAt BIGINT NOT NULL DEFAULT 0");
                }
            }
    );

    private final Database database;
    private final Logger logger;

    public SchemaMigrator(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    /** @return the schema version after migrating */
    public int migrate() {
        try (Connection connection = database.connection()) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS lifestealz_schema (version INT NOT NULL)");
            }
            int current = currentVersion(connection);
            if (current > MIGRATIONS.size()) {
                throw new StorageException("Database schema version " + current + " is newer than this plugin supports ("
                        + MIGRATIONS.size() + "). Did you downgrade LifeStealZ?");
            }
            for (int version = current + 1; version <= MIGRATIONS.size(); version++) {
                logger.info("Migrating database schema to version " + version);
                MIGRATIONS.get(version - 1).apply(connection, database.dialect());
                try (PreparedStatement insert = connection.prepareStatement("INSERT INTO lifestealz_schema (version) VALUES (?)")) {
                    insert.setInt(1, version);
                    insert.executeUpdate();
                }
            }
            return MIGRATIONS.size();
        } catch (SQLException e) {
            throw new StorageException("Database migration failed", e);
        }
    }

    public static int latestVersion() {
        return MIGRATIONS.size();
    }

    private static int currentVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT MAX(version) FROM lifestealz_schema")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    static boolean columnExists(Connection connection, String table, String column) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        try (ResultSet rs = meta.getColumns(connection.getCatalog(), null, table, null)) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) return true;
            }
        }
        return false;
    }
}
