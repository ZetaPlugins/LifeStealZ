package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemParser;
import com.zetaplugins.lifestealz.plugin.item.ItemValidator;
import com.zetaplugins.zetacore.config.ConfigService;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;

@Service(eagerlyLoad = true)
public final class SettingsService {
    private final ConfigService configService;
    private volatile PluginSettings current;

    public SettingsService(ConfigService configService) {
        this.configService = configService;
    }

    @PostConstruct
    void load() {
        ItemCatalog items = ItemParser.parse(configService.getConfig("items"));
        ItemValidator.validate(items);
        current = PluginSettings.from(configService.getSnapshot(MainConfig.class), items);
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
