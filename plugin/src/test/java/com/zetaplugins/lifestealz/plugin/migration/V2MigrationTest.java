package com.zetaplugins.lifestealz.plugin.migration;

import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsMapper;
import com.zetaplugins.lifestealz.plugin.config.StorageConfig;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemParser;
import com.zetaplugins.lifestealz.plugin.item.ItemType;
import com.zetaplugins.lifestealz.plugin.item.ParticleColor;
import com.zetaplugins.zetacore.config.ConfigMapper;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

/** The files in {@code v2/} are the ones shipped with v2. */
class V2MigrationTest {
    @TempDir
    Path folder;
    private final List<String> warnings = new ArrayList<>();
    private final Logger logger = Logger.getAnonymousLogger();

    @BeforeEach
    void copyV2Files() throws IOException {
        for (String name : List.of("config.yml", "items.yml", "storage.yml")) {
            try (InputStream in = resource("v2/" + name)) {
                Files.copy(in, folder.resolve(name));
            }
        }
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getLevel() == Level.WARNING) warnings.add(record.getMessage());
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
    }

    private static InputStream resource(String name) {
        return V2MigrationTest.class.getClassLoader().getResourceAsStream(name);
    }

    private static YamlConfiguration shipped(String name) {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(resource(name), StandardCharsets.UTF_8));
    }

    private boolean migrate() throws IOException {
        return new V2Migration(folder, shipped("config.yml"), logger).run();
    }

    private YamlConfiguration file(String name) {
        return YamlConfiguration.loadConfiguration(folder.resolve(name).toFile());
    }

    private void change(String name, String from, String to) throws IOException {
        String text = Files.readString(folder.resolve(name));
        assertThat(text).contains(from);
        Files.writeString(folder.resolve(name), text.replace(from, to));
    }

    private MainConfig config() {
        return ConfigMapper.map(file("config.yml"), MainConfig.class);
    }

    /** Loads everything like the plugin does. */
    private PluginSettings settings() {
        return PluginSettings.from(config(), new YamlConfiguration(), ItemParser.parse(file("items.yml")), new Properties());
    }

    @Test
    void defaultsOfV2BecomeDefaultsOfV3() throws IOException {
        String items = Files.readString(folder.resolve("items.yml"));
        String storage = Files.readString(folder.resolve("storage.yml"));

        assertThat(migrate()).isTrue();

        assertThat(file("config.yml").getValues(true).toString()).isEqualTo(shipped("config.yml").getValues(true).toString());
        assertThat(Files.readString(folder.resolve("config.yml"))).contains("# How many hearts a new player starts with");
        assertThat(folder.resolve("items.yml")).hasContent(items);
        assertThat(folder.resolve("storage.yml")).hasContent(storage);
        assertThat(warnings).isEmpty();
        settings();
    }

    @Test
    void runsOnceAndKeepsTheOldFiles() throws IOException {
        String old = Files.readString(folder.resolve("config.yml"));

        assertThat(migrate()).isTrue();
        String converted = Files.readString(folder.resolve("config.yml"));
        assertThat(migrate()).isFalse();

        assertThat(folder.resolve("config.yml")).hasContent(converted);
        assertThat(folder.resolve("v2-backup/config.yml")).hasContent(old);
        assertThat(folder.resolve("v2-backup/items.yml")).exists();
        assertThat(folder.resolve("v2-backup/storage.yml")).exists();
        assertThat(folder.resolve("v2-backup-2")).doesNotExist();
    }

    @Test
    void leavesNewServersAlone() throws IOException {
        Files.delete(folder.resolve("config.yml"));
        assertThat(migrate()).isFalse();
        assertThat(folder.resolve("config.yml")).doesNotExist();

        assertThat(V2Config.isV2(shipped("config.yml"))).isFalse();
        assertThat(V2Config.isV2(new YamlConfiguration())).isFalse();
    }

    /** Changes every setting of v2 that still exists, so that none can be forgotten. */
    @Test
    void keepsEverySetting() throws IOException {
        Files.writeString(folder.resolve("config.yml"), """
                lang: de-DE
                checkForUpdates: false
                startHearts: 11
                maxHearts: 31
                reviveHearts: 5
                heartsPerKill: 2
                heartsPerNaturalDeath: 3
                minHearts: 4
                enforceMaxHeartsOnAdminCommands: true
                heartItem: {default: a, withdraw: a, kill: b, naturalDeath: c, heartGainCooldown: d, maxHearts: e}
                dropHeartsPlayer: true
                dropHeartsNatural: false
                dropHeartsIfMax: false
                looseHeartsToNature: false
                looseHeartsToPlayer: false
                announceElimination: false
                allowDyingFromWithdraw: false
                minWithdrawHearts: 6
                healOnHeartUse: true
                playTotemEffect: true
                heartCooldown: 1500
                maxRevives: 7
                preventCustomItemsInItemFrames: false
                disablePlayerBanOnElimination: true
                heartRewardOnElimination: false
                eliminationCommands: ["say &player& out"]
                heartuseCommands: [use]
                reviveuseCommands: [revive]
                reviveStartCommands: [start]
                showBossbar: true
                bossbarColor: blue
                bossbarStyle: SEGMENTED_6
                gracePeriod: {enabled: true, duration: 90, announce: false, playSound: false, damageFromPlayers: true,
                  damageToPlayers: true, useHearts: true, looseHearts: true, gainHearts: true, allowWithdraw: true}
                bypassPermission: {enabled: false, useHearts: true, looseHearts: true, gainHearts: true}
                heartGainCooldown: {enabled: true, cooldown: 30000, dropOnCooldown: false, preventPickup: false}
                antiAlt: {enabled: false, logAttempt: false, preventKill: true, sendMessage: true, commands: [alt]}
                webhook: {elimination: true, revive: true, url: "https://example.com/hook"}
                """);
        Files.writeString(folder.resolve("items.yml"), String.join("\n",
                List.of("a", "b", "c", "d", "e").stream().map(id -> id + ": {customItemType: heart, craftable: false, despawnable: true}").toList()));

        migrate();

        assertThat(warnings).isEmpty();
        MainConfig c = config();
        assertThat(c.lang).isEqualTo("de-DE");
        assertThat(List.of(c.hearts.start, c.hearts.max, c.hearts.revive, c.hearts.min, c.hearts.maxRevives)).containsExactly(11, 31, 5, 4, 7);
        assertThat(c.elimination.mode).isEqualTo(EliminationMode.RESPAWN);
        assertThat(c.elimination.commands).containsExactly("say &player& out");
        assertThat(c.heartUse.cooldown).isEqualTo(2);
        assertThat(c.heartGainCooldown.duration).isEqualTo(30);
        assertThat(List.of(c.heartItems.withdraw, c.heartItems.kill, c.heartItems.naturalDeath, c.heartItems.heartGainCooldown,
                c.heartItems.maxHearts)).containsExactly("a", "b", "c", "d", "e");

        YamlConfiguration converted = file("config.yml");
        YamlConfiguration defaults = shipped("config.yml");
        List<String> unchanged = defaults.getKeys(true).stream()
                .filter(key -> !defaults.isConfigurationSection(key) && !key.startsWith("resourcePack."))
                .filter(key -> !key.equals("elimination.duration")) // new in v3
                .filter(key -> defaults.get(key).equals(converted.get(key))).toList();
        assertThat(unchanged).isEmpty();
        settings();
    }

    @Test
    void repairsLimitsV3WouldReject() throws IOException {
        change("config.yml", "maxHearts: 20", "maxHearts: 5");
        change("config.yml", "minHearts: 0\n# This", "minHearts: 1\n# This");
        change("config.yml", "kill: \"defaultheart\"", "kill: \"gone\"");

        migrate();

        MainConfig c = config();
        assertThat(c.hearts.max).isEqualTo(10);
        assertThat(c.hearts.revive).isEqualTo(2);
        assertThat(c.heartItems.kill).isEqualTo("defaultheart");
        assertThat(warnings).hasSize(4).anyMatch(w -> w.contains("hearts.max")).anyMatch(w -> w.contains("hearts.revive"))
                .anyMatch(w -> w.contains("'gone'"));
        settings();
    }

    @Test
    void warnsAboutRemovedFeaturesInUse() throws IOException {
        change("config.yml", "preventTotems: false", "preventTotems: true");
        change("config.yml", "gracePeriod:\n  # If a grace period should be enabled\n  enabled: false",
                "gracePeriod:\n  enabled: true");
        change("config.yml", "damageToPlayers: false", "damageToPlayers: true");

        migrate();

        assertThat(warnings).anyMatch(w -> w.contains("preventTotems")).anyMatch(w -> w.contains("gracePeriod.pvp"))
                .anyMatch(w -> w.contains("gracePeriod.playSound")).noneMatch(w -> w.contains("gracePeriod.announce"));
        assertThat(config().gracePeriod.pvp).isFalse();
    }

    @Test
    void writesWhatV2UsedForInvalidItemValues() throws IOException {
        Files.writeString(folder.resolve("items.yml"), """
                # my items
                defaultheart:
                  customItemType: heart
                  craftable: true
                  recipes:
                    1:
                      rowOne: [DIRT, DIRT, DIRT, DIRT]
                      rowTwo: [DIRT, DIRT, DIRT]
                      rowThree: [DIRT, DIRT, DIRT]
                cursed: {customItemType: heart, customHeartValue: -1}
                odd: {customItemType: hart, particleColor: BEIGE, decoyMaterial: NOPE, recipe: {rowOne: []}}
                """);

        migrate();

        assertThat(Files.readString(folder.resolve("items.yml"))).contains("# my items");
        ItemCatalog items = ItemParser.parse(file("items.yml"));
        assertThat(items.find("defaultheart").orElseThrow().recipes().getFirst().slots()).hasSize(9);
        assertThat(items.find("defaultheart").orElseThrow().despawnable()).isFalse();
        assertThat(items.find("cursed").orElseThrow().type()).isEqualTo(ItemType.NON_USABLE);
        assertThat(items.find("odd").orElseThrow().type()).isEqualTo(ItemType.NONE);
        assertThat(items.find("odd").orElseThrow().craftable()).isFalse();
        assertThat(items.find("odd").orElseThrow().beacon().particleColor()).isEqualTo(ParticleColor.WHITE);
        assertThat(items.find("odd").orElseThrow().beacon().decoy()).isEqualTo(Material.RED_STAINED_GLASS);
        settings();
    }

    @Test
    void storageValuesMayHaveAnyType() throws IOException {
        change("storage.yml", "type: \"SQLite\"", "type: \"MariaDB\"");
        change("storage.yml", "password: \"password\"", "password: 12345");
        change("storage.yml", "port: 3306", "port: \"3307\"");

        migrate();

        StorageConfig storage = ConfigMapper.map(file("storage.yml"), StorageConfig.class);
        assertThat(storage.password).isEqualTo("12345");
        assertThat(storage.port).isEqualTo(3307);
        SettingsMapper.toStorage(storage, folder);
    }

    @Test
    void recognizesDisplaysOfV2() {
        assertThat(V2BeaconDisplays.isFromV2(new Location(null, -5, 64, 12))).isTrue();
        assertThat(V2BeaconDisplays.isFromV2(new Location(null, -4.65, 64, 12.35))).isTrue();
        assertThat(V2BeaconDisplays.isFromV2(new Location(null, 5.25, 64, 12.25))).isTrue();
        assertThat(V2BeaconDisplays.isFromV2(new Location(null, 5.5, 64, 12.5))).isFalse();
        assertThat(V2BeaconDisplays.isFromV2(new Location(null, 5, 64.5, 12))).isFalse();
    }
}
