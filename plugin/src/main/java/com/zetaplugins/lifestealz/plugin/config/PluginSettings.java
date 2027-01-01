package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.pack.PackSettings;
import com.zetaplugins.lifestealz.plugin.webhook.WebhookSettings;

import java.time.Duration;
import java.util.Optional;
import java.util.Properties;

/**
 * @param resourcePack empty if it is turned off
 * @param webhook      empty if it is turned off
 */
public record PluginSettings(
        LifestealSettings rules,
        boolean gracePeriodEnabled,
        Duration gracePeriodDuration,
        boolean bypassEnabled,
        RevivePolicy revivePolicy,
        boolean enforceMaxOnAdminCommands,
        ItemSettings items,
        Optional<PackSettings> resourcePack,
        Optional<WebhookSettings> webhook
) {
    /** @param officialPack see {@link PackSettings#from} */
    public static PluginSettings from(MainConfig config, ItemCatalog catalog, Properties officialPack) {
        LifestealSettings rules = SettingsMapper.toSettings(config);
        return new PluginSettings(
                rules,
                config.gracePeriod.enabled,
                Duration.ofSeconds(Math.max(0, config.gracePeriod.duration)),
                config.bypass.enabled,
                new RevivePolicy(rules.hearts().revive(), config.hearts.maxRevives),
                config.hearts.enforceMaxOnAdminCommands,
                ItemSettings.from(config, rules, catalog),
                PackSettings.from(config.resourcePack, officialPack),
                WebhookSettings.from(config.webhook));
    }
}
