package com.zetaplugins.lifestealz.storage.jdbc;

import com.zetaplugins.lifestealz.storage.StorageSettings;

public enum Dialect {
    SQLITE("org.sqlite.JDBC") {
        @Override
        public String jdbcUrl(StorageSettings settings) {
            return "jdbc:sqlite:" + settings.sqliteFile().toAbsolutePath();
        }

        @Override
        String upsertSuffix() {
            return " ON CONFLICT(uuid) DO UPDATE SET " + assignments("excluded.%s");
        }
    },
    MYSQL("com.mysql.cj.jdbc.Driver") {
        @Override
        public String jdbcUrl(StorageSettings s) {
            return "jdbc:mysql://" + s.host() + ":" + s.port() + "/" + s.database();
        }

        @Override
        String upsertSuffix() {
            return " ON DUPLICATE KEY UPDATE " + assignments("VALUES(%s)");
        }
    };

    static final String[] COLUMNS = {
            "uuid", "name", "maxhp", "hasbeenRevived", "craftedHearts", "craftedRevives", "killedOtherPlayers", "firstJoin"
    };

    private final String driverClass;

    Dialect(String driverClass) {
        this.driverClass = driverClass;
    }

    public String driverClass() {
        return driverClass;
    }

    public abstract String jdbcUrl(StorageSettings settings);

    abstract String upsertSuffix();

    /** Insert a full row, or overwrite every column if the UUID exists. */
    String upsert() {
        String placeholders = String.join(", ", java.util.Collections.nCopies(COLUMNS.length, "?"));
        return "INSERT INTO hearts (" + String.join(", ", COLUMNS) + ") VALUES (" + placeholders + ")" + upsertSuffix();
    }

    private static String assignments(String valueFormat) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < COLUMNS.length; i++) { // skip uuid
            if (i > 1) sb.append(", ");
            sb.append(COLUMNS[i]).append(" = ").append(String.format(valueFormat, COLUMNS[i]));
        }
        return sb.toString();
    }
}
