package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.item.ItemParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GracePeriodTest {
    private static final Instant JOIN = Instant.parse("2027-01-01T00:00:00Z");

    private static PluginSettings settings(boolean enabled) {
        MainConfig config = new MainConfig();
        config.gracePeriod.enabled = enabled;
        config.gracePeriod.duration = 60;
        return PluginSettings.from(config, ItemParser.parse(YamlConfiguration.loadConfiguration(new InputStreamReader(
                GracePeriodTest.class.getResourceAsStream("/items.yml"), StandardCharsets.UTF_8))), new Properties());
    }

    private static void assertLeft(Instant firstJoin, long secondsLater, boolean enabled, long expected) {
        PlayerRecord player = PlayerRecord.create(UUID.randomUUID(), "alice", Health.ofHearts(10), firstJoin);
        Instant now = JOIN.plusSeconds(secondsLater);
        assertThat(ParticipantFactory.gracePeriodLeft(player, now, settings(enabled))).isEqualTo(Duration.ofSeconds(expected));
        assertThat(ParticipantFactory.inGracePeriod(player, now, settings(enabled))).isEqualTo(expected > 0);
    }

    @Test
    void countsDownFromTheFirstJoin() {
        assertLeft(JOIN, 0, true, 60);
        assertLeft(JOIN, 59, true, 1);
        assertLeft(JOIN, 60, true, 0);
        assertLeft(JOIN, 1000, true, 0);
    }

    @Test
    void noneIfDisabledOrFirstJoinIsUnknown() {
        assertLeft(JOIN, 0, false, 0);
        assertLeft(Instant.EPOCH, 0, true, 0);
    }
}
