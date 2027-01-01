package com.zetaplugins.lifestealz.plugin.command.admin;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DebugSubCommandTest {
    private static YamlConfiguration yaml(String text) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(text);
        return config;
    }

    @Test
    void secretsAreNotPartOfTheReport() throws InvalidConfigurationException {
        YamlConfiguration config = yaml("type: MySQL\npassword: 123456\nwebhook:\n  url: https://discord.com/secret\n");

        String report = DebugSubCommand.redacted(config, "password", "webhook.url");

        assertThat(report).contains("type: MySQL", "password: REDACTED", "url: REDACTED")
                .doesNotContain("123456", "discord.com");
        assertThat(config.getInt("password")).as("the active config").isEqualTo(123456);
    }

    @Test
    void unsetSecretsStayRecognizable() throws InvalidConfigurationException {
        String report = DebugSubCommand.redacted(yaml("webhook:\n  url: \"\"\n"), "webhook.url", "password");

        assertThat(report).doesNotContain("REDACTED", "password");
    }
}
