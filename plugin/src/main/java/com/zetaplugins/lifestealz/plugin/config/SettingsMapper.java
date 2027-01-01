package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.EliminationTimer;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings.*;
import com.zetaplugins.lifestealz.plugin.command.DurationParser;
import com.zetaplugins.lifestealz.storage.StorageSettings;
import com.zetaplugins.lifestealz.storage.jdbc.Dialect;
import org.bukkit.configuration.ConfigurationSection;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;

public final class SettingsMapper {
    private SettingsMapper() {}

    /**
     * @throws IllegalArgumentException with a message fit for the console if a value is invalid
     */
    public static LifestealSettings toSettings(MainConfig c) {
        requireAtLeast("hearts.min", c.hearts.min, 0);
        requireAtLeast("hearts.start", c.hearts.start, c.hearts.min + 1);
        requireAtLeast("hearts.revive", c.hearts.revive, c.hearts.min + 1);
        requireAtLeast("hearts.max", c.hearts.max, c.hearts.start);
        requireAtLeast("death.heartsPerKill", c.death.heartsPerKill, 0);
        requireAtLeast("death.heartsPerNaturalDeath", c.death.heartsPerNaturalDeath, 0);
        requireAtLeast("heartGainCooldown.duration", c.heartGainCooldown.duration, 0);

        return new LifestealSettings(
                new HeartLimits(Health.ofHearts(c.hearts.start), Health.ofHearts(c.hearts.max),
                        Health.ofHearts(c.hearts.revive), Health.ofHearts(c.hearts.min)),
                new DeathRules(Health.ofHearts(c.death.heartsPerKill), Health.ofHearts(c.death.heartsPerNaturalDeath),
                        c.death.loseHeartsToPlayers, c.death.loseHeartsToNature,
                        c.death.dropHeartsOnKill, c.death.dropHeartsOnNaturalDeath, c.death.dropHeartsIfKillerAtMax),
                new EliminationRules(c.elimination.mode, c.elimination.announce, c.elimination.rewardKiller,
                        c.elimination.commands),
                new HeartGainCooldown(c.heartGainCooldown.enabled, Duration.ofSeconds(c.heartGainCooldown.duration),
                        c.heartGainCooldown.dropOnCooldown),
                new AntiAlt(c.antiAlt.enabled, c.antiAlt.preventKill, c.antiAlt.logAttempt, c.antiAlt.sendMessage,
                        c.antiAlt.commands),
                new Protection(c.gracePeriod.loseHearts, c.gracePeriod.gainHearts),
                new Protection(c.bypass.loseHearts, c.bypass.gainHearts)
        );
    }

    /**
     * Reads config.yml directly, because {@link MainConfig} can't have a setting that is either a text like "7d" or a
     * number of seconds without quotes.
     *
     * @throws IllegalArgumentException with a message fit for the console if the duration is invalid
     */
    public static EliminationTimer toEliminationTimer(ConfigurationSection config, Health returnHealth) {
        String text = config.getString("elimination.duration", "0").trim();
        Duration duration = text.equals("0") ? Duration.ZERO : DurationParser.parse(text)
                .orElseThrow(() -> new IllegalArgumentException("config.yml: elimination.duration must be a time like "
                        + "\"12h\" or \"7d\", or \"0\" for no limit (is \"" + text + "\")"));
        return new EliminationTimer(duration, returnHealth);
    }

    public static StorageSettings toStorage(StorageConfig c, Path dataFolder) {
        return switch (c.type.toLowerCase(Locale.ROOT)) {
            case "sqlite" -> StorageSettings.sqlite(dataFolder.resolve("userData.db"));
            // The MySQL driver also works with MariaDB, and Paper has no other.
            case "mysql", "mariadb" -> new StorageSettings(Dialect.MYSQL, null, c.host, c.port, c.database, c.username,
                    c.password, Math.max(1, c.poolSize));
            default -> throw new IllegalArgumentException("storage.yml: unknown type '" + c.type
                    + "'. Use \"SQLite\", \"MySQL\" or \"MariaDB\".");
        };
    }

    private static void requireAtLeast(String key, long value, long min) {
        if (value < min) throw new IllegalArgumentException("config.yml: " + key + " must be at least " + min + " (is " + value + ")");
    }
}
