package com.zetaplugins.lifestealz.plugin.metrics;

import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import com.zetaplugins.lifestealz.plugin.config.StorageConfig;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.integration.bstats.Metrics;
import com.zetaplugins.zetacore.integration.bstats.MetricsCustomizer;

import java.util.Locale;

@Service
public final class Charts implements MetricsCustomizer {
    private final MainConfig config;
    private final String storageType;

    public Charts(MainConfig config, StorageConfig storage) {
        this.config = config;
        this.storageType = storageName(storage.type); // only changes with a restart
    }

    @Override
    public void customize(Metrics metrics) {
        metrics.addCustomChart(new Metrics.SimplePie("storage_type", () -> storageType));
        metrics.addCustomChart(new Metrics.SimplePie("language", () -> config.lang));
    }

    private static String storageName(String type) {
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "sqlite" -> "SQLite";
            case "mysql" -> "MySQL";
            default -> type;
        };
    }
}
