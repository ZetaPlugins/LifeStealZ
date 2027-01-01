package com.zetaplugins.lifestealz.plugin.webhook;

import com.zetaplugins.lifestealz.plugin.config.MainConfig;

import java.net.URI;
import java.util.Optional;

/** Where Discord messages go and which events send one. */
public record WebhookSettings(URI url, boolean elimination, boolean revive) {
    /**
     * @return empty if no event sends a message
     * @throws IllegalArgumentException with a message fit for the console if the link is invalid
     */
    public static Optional<WebhookSettings> from(MainConfig.Webhook config) {
        if (!config.elimination && !config.revive) return Optional.empty();
        return Optional.of(new WebhookSettings(parseUrl(config.url.trim()), config.elimination, config.revive));
    }

    private static URI parseUrl(String url) {
        try {
            URI uri = URI.create(url);
            if (("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())) && uri.getHost() != null) {
                return uri;
            }
        } catch (IllegalArgumentException ignored) {
            // reported below
        }
        // Without the value, as anyone who knows the link can post to the channel.
        throw new IllegalArgumentException("config.yml: webhook.url must be an http or https link");
    }

    /** The link contains a secret token, so keep it out of logs. */
    @Override
    public String toString() {
        return "WebhookSettings[elimination=" + elimination + ", revive=" + revive + "]";
    }
}
