package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.settings.LifestealSettings;

import java.time.Duration;

public record PluginSettings(
        LifestealSettings rules,
        boolean gracePeriodEnabled,
        Duration gracePeriodDuration,
        boolean bypassEnabled
) {
    public static PluginSettings from(MainConfig config) {
        return new PluginSettings(
                SettingsMapper.toSettings(config),
                config.gracePeriod.enabled,
                Duration.ofSeconds(Math.max(0, config.gracePeriod.duration)),
                config.bypass.enabled);
    }
}
