package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemParser;
import com.zetaplugins.lifestealz.plugin.item.ItemValidator;
import com.zetaplugins.lifestealz.plugin.migration.V2Config;
import com.zetaplugins.zetacore.config.ConfigService;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

@Service(eagerlyLoad = true)
public final class SettingsService {
    private final ConfigService configService;
    private final Properties officialPack = readOfficialPack();
    private volatile PluginSettings current;

    public SettingsService(ConfigService configService) {
        this.configService = configService;
    }

    @PostConstruct
    void load() {
        if (V2Config.isV2(configService.getConfig("config"))) {
            throw new IllegalArgumentException("config.yml is from LifeStealZ v2. It is converted when the server starts.");
        }
        ItemCatalog items = ItemParser.parse(configService.getConfig("items"));
        ItemValidator.validate(items);
        current = PluginSettings.from(configService.getSnapshot(MainConfig.class), configService.getConfig("config"),
                items, officialPack);
    }

    /** Written by the build. */
    private static Properties readOfficialPack() {
        Properties properties = new Properties();
        try (InputStream in = SettingsService.class.getResourceAsStream("/resourcepack.properties")) {
            if (in != null) properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }

    public PluginSettings get() {
        return current;
    }

    /**
     * Re-reads the config files. If config.yml or items.yml is invalid, the previous settings stay active.
     * @throws IllegalArgumentException describing the invalid value
     */
    public void reload() {
        configService.reload();
        load();
    }
}
