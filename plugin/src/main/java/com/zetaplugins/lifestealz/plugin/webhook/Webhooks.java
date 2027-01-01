package com.zetaplugins.lifestealz.plugin.webhook;

import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.di.annotation.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.logging.Logger;

/** Tells a Discord channel about eliminations and revives, if configured. Never blocks the server thread. */
@Service
public final class Webhooks {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final SettingsService settings;
    private final Messages messages;
    private final Logger logger;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    public Webhooks(SettingsService settings, Messages messages, Logger logger) {
        this.settings = settings;
        this.messages = messages;
        this.logger = logger;
    }

    /** @param killer who eliminated the player, or null if nobody did */
    public void eliminated(String player, String killer) {
        settings.get().webhook().filter(WebhookSettings::elimination).ifPresent(webhook -> send(webhook.url(),
                killer == null
                        ? embed("webhookElimination", "webhookEliminationNature", Map.of("%player%", player))
                        : embed("webhookElimination", "webhookElimination", Map.of("%player%", player, "%killer%", killer))));
    }

    public void revived(String player, String reviver) {
        settings.get().webhook().filter(WebhookSettings::revive).ifPresent(webhook -> send(webhook.url(),
                embed("webhookRevive", "webhookRevive", Map.of("%player%", player, "%reviver%", reviver))));
    }

    private DiscordEmbed embed(String event, String textKey, Map<String, String> names) {
        return DiscordEmbed.of(messages.raw(event + "Title"), messages.raw(textKey), messages.raw(event + "Color"), names);
    }

    private void send(URI url, DiscordEmbed embed) {
        HttpRequest request = HttpRequest.newBuilder(url)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(embed.toJson()))
                .build();
        http.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, error) -> {
            if (error != null) {
                logger.warning("Could not send the Discord webhook: " + error);
            } else if (response.statusCode() / 100 != 2) {
                logger.warning("Discord rejected the webhook with status " + response.statusCode());
            }
        });
    }
}
