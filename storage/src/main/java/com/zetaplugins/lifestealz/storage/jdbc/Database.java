package com.zetaplugins.lifestealz.storage.jdbc;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zetaplugins.lifestealz.storage.StorageException;
import com.zetaplugins.lifestealz.storage.StorageSettings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

public final class Database implements AutoCloseable {
    private final Dialect dialect;
    private final HikariDataSource dataSource;

    private Database(Dialect dialect, HikariDataSource dataSource) {
        this.dialect = dialect;
        this.dataSource = dataSource;
    }

    public static Database open(StorageSettings settings) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("LifeStealZ-" + settings.dialect());
        config.setDriverClassName(settings.dialect().driverClass());
        config.setJdbcUrl(settings.dialect().jdbcUrl(settings));
        config.setConnectionTimeout(10_000);

        if (settings.dialect() == Dialect.SQLITE) {
            createParentDirectory(settings.sqliteFile());
            config.setMaximumPoolSize(1);
            config.addDataSourceProperty("journal_mode", "WAL");
            config.addDataSourceProperty("busy_timeout", "5000");
        } else {
            config.setUsername(settings.username());
            config.setPassword(settings.password());
            config.setMaximumPoolSize(settings.poolSize());
            config.setIdleTimeout(600_000);
            config.setMaxLifetime(1_800_000);
        }

        try {
            return new Database(settings.dialect(), new HikariDataSource(config));
        } catch (RuntimeException e) {
            throw new StorageException("Could not connect to " + settings, e);
        }
    }

    public Dialect dialect() {
        return dialect;
    }

    public Connection connection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private static void createParentDirectory(Path file) {
        Path parent = file.toAbsolutePath().getParent();
        if (parent == null) return;
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new StorageException("Could not create directory " + parent, e);
        }
    }
}
