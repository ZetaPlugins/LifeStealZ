package com.zetaplugins.lifestealz.plugin.webhook;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookTest {
    private final MainConfig.Webhook config = new MainConfig.Webhook();

    private static JsonObject embed(DiscordEmbed embed) {
        return JsonParser.parseString(embed.toJson()).getAsJsonObject().getAsJsonArray("embeds").get(0).getAsJsonObject();
    }

    @Test
    void offByDefaultWithoutNeedingALink() {
        assertThat(WebhookSettings.from(config)).isEmpty();
    }

    @Test
    void readsLinkAndEvents() {
        config.revive = true;
        config.url = " https://discord.com/api/webhooks/1/token ";

        WebhookSettings settings = WebhookSettings.from(config).orElseThrow();

        assertThat(settings.url()).hasToString("https://discord.com/api/webhooks/1/token");
        assertThat(settings.revive()).isTrue();
        assertThat(settings.elimination()).isFalse();
        assertThat(settings.toString()).doesNotContain("token");
    }

    @Test
    void rejectsInvalidLinkWithoutLeakingIt() {
        config.elimination = true;
        for (String url : new String[]{"", "discord.com/secret", "ftp://discord.com/secret", "https://secret link"}) {
            config.url = url;
            assertThatThrownBy(() -> WebhookSettings.from(config)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("webhook.url").hasMessageNotContaining("secret");
        }
    }

    @Test
    void escapesNamesButKeepsMarkdownOfTheTemplate() {
        JsonObject embed = embed(DiscordEmbed.of("A \"title\"", "**%player%**\nby %killer%", "ea3323",
                Map.of("%player%", "_Bob_", "%killer%", "alice")));

        assertThat(embed.get("title").getAsString()).isEqualTo("A \"title\"");
        assertThat(embed.get("description").getAsString()).isEqualTo("**\\_Bob\\_**\nby alice");
        assertThat(embed.get("color").getAsInt()).isEqualTo(0xea3323);
    }

    @Test
    void toleratesOtherColors() {
        assertThat(embed(new DiscordEmbed("t", "d", "#00ff00")).get("color").getAsInt()).isEqualTo(0x00ff00);
        assertThat(embed(new DiscordEmbed("t", "d", "red")).has("color")).isFalse();
    }
}
