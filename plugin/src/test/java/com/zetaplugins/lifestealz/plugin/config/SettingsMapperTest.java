package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemParser;
import com.zetaplugins.lifestealz.storage.jdbc.Dialect;
import com.zetaplugins.zetacore.config.ConfigMapper;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The shipped config files must map cleanly, and to the same values as the field defaults. */
class SettingsMapperTest {

    private static YamlConfiguration yaml(String resource) {
        var stream = SettingsMapperTest.class.getClassLoader().getResourceAsStream(resource);
        assertThat(stream).as(resource).isNotNull();
        return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    private static <T> T load(String resource, Class<T> type) {
        return ConfigMapper.map(yaml(resource), type);
    }

    @Test
    void shippedConfigMatchesFieldDefaults() {
        assertThat(SettingsMapper.toSettings(load("config.yml", MainConfig.class)))
                .isEqualTo(SettingsMapper.toSettings(new MainConfig()));
    }

    @Test
    void shippedItemSettingsMatchFieldDefaults() {
        ItemCatalog items = ItemParser.parse(yaml("items.yml"));
        assertThat(PluginSettings.from(load("config.yml", MainConfig.class), new YamlConfiguration(), items, new Properties()).items())
                .isEqualTo(PluginSettings.from(new MainConfig(), new YamlConfiguration(), items, new Properties()).items());
    }

    @Test
    void withdrawingToEliminationIsNeverPossibleWhenRespawning() {
        MainConfig config = new MainConfig();
        ItemCatalog items = ItemParser.parse(yaml("items.yml"));
        assertThat(PluginSettings.from(config, new YamlConfiguration(), items, new Properties()).items().withdrawal().rules().allowElimination()).isTrue();

        config.elimination.mode = EliminationMode.RESPAWN;
        assertThat(PluginSettings.from(config, new YamlConfiguration(), items, new Properties()).items().withdrawal().rules().allowElimination()).isFalse();
    }

    @Test
    void rejectsUnknownHeartItem() {
        MainConfig config = new MainConfig();
        config.heartItems.kill = "nope";
        ItemCatalog items = ItemParser.parse(yaml("items.yml"));

        assertThatThrownBy(() -> PluginSettings.from(config, new YamlConfiguration(), items, new Properties())).hasMessageContaining("heartItems.kill").hasMessageContaining("nope");
    }

    @Test
    void shippedConfigValues() {
        PluginSettings settings = PluginSettings.from(load("config.yml", MainConfig.class), new YamlConfiguration(), ItemParser.parse(yaml("items.yml")), new Properties());
        LifestealSettings rules = settings.rules();

        assertThat(rules.hearts().start()).isEqualTo(Health.ofHearts(10));
        assertThat(rules.hearts().max()).isEqualTo(Health.ofHearts(20));
        assertThat(rules.death().lossOnPlayerKill()).isEqualTo(Health.ofHearts(1));
        assertThat(rules.elimination().mode()).isEqualTo(EliminationMode.BAN);
        assertThat(rules.elimination().commands()).isEmpty();
        assertThat(rules.heartGainCooldown().duration()).isEqualTo(Duration.ofSeconds(120));
        assertThat(settings.gracePeriodDuration()).isEqualTo(Duration.ofSeconds(60));
        assertThat(settings.bypassEnabled()).isTrue();
        assertThat(settings.revivePolicy()).isEqualTo(RevivePolicy.unlimited(Health.ofHearts(1)));
        assertThat(settings.enforceMaxOnAdminCommands()).isFalse();
    }

    @Test
    void readsUserValues() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("elimination.mode", "spectator");
        yaml.set("elimination.commands", List.of("say &player& is out"));
        yaml.set("heartGainCooldown.duration", 30);

        LifestealSettings rules = SettingsMapper.toSettings(ConfigMapper.map(yaml, MainConfig.class));

        assertThat(rules.elimination().mode()).isEqualTo(EliminationMode.SPECTATOR);
        assertThat(rules.elimination().commands()).containsExactly("say &player& is out");
        assertThat(rules.heartGainCooldown().duration()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void eliminationsLastUntilRevivedByDefault() {
        assertThat(eliminationDuration(yaml("config.yml"))).isEqualTo(Duration.ZERO);
        assertThat(eliminationDuration(new YamlConfiguration())).isEqualTo(Duration.ZERO);
    }

    @Test
    void readsEliminationDurationWithAndWithoutQuotes() throws InvalidConfigurationException {
        assertThat(eliminationDuration("\"1d12h\"")).isEqualTo(Duration.ofHours(36));
        assertThat(eliminationDuration("7d")).isEqualTo(Duration.ofDays(7));
        assertThat(eliminationDuration("3600")).isEqualTo(Duration.ofHours(1));
        assertThat(eliminationDuration("0")).isEqualTo(Duration.ZERO);
        assertThatThrownBy(() -> eliminationDuration("a week"))
                .hasMessageContaining("elimination.duration").hasMessageContaining("a week");
        assertThatThrownBy(() -> eliminationDuration("-1")).hasMessageContaining("elimination.duration");
    }

    private static Duration eliminationDuration(String value) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("elimination:\n  duration: " + value);
        ConfigMapper.map(yaml, MainConfig.class); // must not fail either
        return eliminationDuration(yaml);
    }

    private static Duration eliminationDuration(YamlConfiguration yaml) {
        return SettingsMapper.toEliminationTimer(yaml, Health.ofHearts(1)).duration();
    }

    @Test
    void rejectsImpossibleHeartLimits() {
        MainConfig config = new MainConfig();
        config.hearts.max = 5;

        assertThatThrownBy(() -> SettingsMapper.toSettings(config))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("hearts.max");
    }

    @Test
    void storageTypes() {
        Path folder = Path.of("plugins/LifeStealZ");
        StorageConfig sqlite = load("storage.yml", StorageConfig.class);
        assertThat(SettingsMapper.toStorage(sqlite, folder).sqliteFile()).isEqualTo(folder.resolve("userData.db"));

        StorageConfig mysql = new StorageConfig();
        mysql.type = "MySQL";
        assertThat(SettingsMapper.toStorage(mysql, folder).dialect()).isEqualTo(Dialect.MYSQL);

        StorageConfig mariadb = new StorageConfig();
        mariadb.type = "MariaDB";
        assertThat(SettingsMapper.toStorage(mariadb, folder).dialect()).isEqualTo(Dialect.MYSQL);

        StorageConfig unknown = new StorageConfig();
        unknown.type = "Oracle";
        assertThatThrownBy(() -> SettingsMapper.toStorage(unknown, folder)).hasMessageContaining("Oracle");
    }
}
