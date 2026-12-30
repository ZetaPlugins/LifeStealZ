package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;

import java.time.Duration;

public record PluginSettings(
        LifestealSettings rules,
        boolean gracePeriodEnabled,
        Duration gracePeriodDuration,
        boolean bypassEnabled,
        RevivePolicy revivePolicy,
        boolean enforceMaxOnAdminCommands,
        ItemSettings items
) {
    public static PluginSettings from(MainConfig config, ItemCatalog catalog) {
        LifestealSettings rules = SettingsMapper.toSettings(config);
        return new PluginSettings(
                rules,
                config.gracePeriod.enabled,
                Duration.ofSeconds(Math.max(0, config.gracePeriod.duration)),
                config.bypass.enabled,
                new RevivePolicy(rules.hearts().revive(), config.hearts.maxRevives),
                config.hearts.enforceMaxOnAdminCommands,
                ItemSettings.from(config, rules, catalog));
    }
}
