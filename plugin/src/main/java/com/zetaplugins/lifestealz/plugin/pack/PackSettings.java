package com.zetaplugins.lifestealz.plugin.pack;

import com.zetaplugins.lifestealz.plugin.config.MainConfig;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * The resource pack sent to players.
 *
 * @param sha1   lower case hex, or empty if unknown
 * @param prompt raw text, may be blank
 */
public record PackSettings(URI url, String sha1, boolean force, String prompt) {
    private static final Pattern SHA1 = Pattern.compile("[0-9a-f]{40}");

    /**
     * @param official url and sha1 of the pack that belongs to this version of the plugin
     * @return empty if the pack is turned off
     * @throws IllegalArgumentException with a message fit for the console if a value is invalid
     */
    public static Optional<PackSettings> from(MainConfig.ResourcePack config, Properties official) {
        if (!config.enabled) return Optional.empty();
        boolean custom = !config.url.isBlank();
        String url = custom ? config.url.trim() : official.getProperty("url", "");
        String sha1 = (custom ? config.sha1 : official.getProperty("sha1", "")).trim().toLowerCase(Locale.ROOT);
        if (!sha1.isEmpty() && !SHA1.matcher(sha1).matches()) {
            throw new IllegalArgumentException("config.yml: resourcePack.sha1 must be 40 hexadecimal characters");
        }
        return Optional.of(new PackSettings(parseUrl(url), sha1, config.force, config.prompt));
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
        throw new IllegalArgumentException("config.yml: resourcePack.url must be an http or https link (is '" + url + "')");
    }
}
