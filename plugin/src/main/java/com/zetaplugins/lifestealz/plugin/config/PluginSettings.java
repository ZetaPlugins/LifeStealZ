package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;

import java.time.Duration;

public record PluginSettings(
        LifestealSettings rules,
        boolean gracePeriodEnabled,
        Duration gracePeriodDuration,
        boolean bypassEnabled,
        RevivePolicy revivePolicy,
        boolean enforceMaxOnAdminCommands
) {
    public static PluginSettings from(MainConfig config) {
        LifestealSettings rules = SettingsMapper.toSettings(config);
        return new PluginSettings(
                rules,
                config.gracePeriod.enabled,
                Duration.ofSeconds(Math.max(0, config.gracePeriod.duration)),
                config.bypass.enabled,
                new RevivePolicy(rules.hearts().revive(), config.hearts.maxRevives),
                config.hearts.enforceMaxOnAdminCommands);
    }
}
