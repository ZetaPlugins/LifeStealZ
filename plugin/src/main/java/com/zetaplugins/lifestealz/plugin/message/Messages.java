package com.zetaplugins.lifestealz.plugin.message;

import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.messaging.AdventureMessenger;
import com.zetaplugins.zetacore.messaging.Replaceable;
import com.zetaplugins.zetacore.messaging.localization.BukkitLocalizationService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public final class Messages {
    private static final List<String> LANGUAGES = List.of(
            "cs-CZ", "de-DE", "en-US", "es-ES", "fr-FR", "hu-HU", "it-IT", "ja-JP",
            "nl-NL", "pl-PL", "pt-BR", "ru-RU", "tr-TR", "vi-VN", "zh-CN");
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final BukkitLocalizationService localization;
    private final AdventureMessenger messenger;
    private final JavaPlugin plugin;
    /** The bundled texts, for keys an outdated language file lacks. In English if there is no translation. */
    private volatile YamlConfiguration fallback;

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        this.localization = new BukkitLocalizationService(plugin, LANGUAGES);
        this.messenger = new AdventureMessenger(localization);
        this.fallback = loadFallback();
    }

    private YamlConfiguration loadFallback() {
        YamlConfiguration english = bundled("en-US");
        String language = plugin.getConfig().getString("lang", "en-US");
        if (!LANGUAGES.contains(language)) return english;
        YamlConfiguration texts = bundled(language);
        texts.setDefaults(english);
        return texts;
    }

    private YamlConfiguration bundled(String language) {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(plugin.getResource("lang/" + language + ".yml")), StandardCharsets.UTF_8));
    }

    public void reload() {
        localization.reload();
        fallback = loadFallback();
    }

    public void send(CommandSender recipient, String key, Map<String, Object> placeholders) {
        recipient.sendMessage(component(key, placeholders));
    }

    public void broadcast(String key, Map<String, Object> placeholders) {
        Bukkit.getServer().sendMessage(component(key, placeholders));
    }

    public Component component(String key, Map<String, Object> placeholders) {
        return format(raw(key), placeholders);
    }

    /** The text as it is in the language file, for use outside of the game. */
    public String raw(String key) {
        return messenger.getRawMessage(key, Objects.requireNonNullElse(fallback.getString(key), key), false);
    }

    /** Formats a text that isn't from the language file, such as an item name. */
    public Component format(String raw) {
        return format(raw, Map.of());
    }

    private Component format(String raw, Map<String, Object> placeholders) {
        return MINI_MESSAGE.deserialize(
                messenger.replacePlaceholdersWithAccentColors("<!i>" + raw, replaceables(placeholders)));
    }

    private static Replaceable<?>[] replaceables(Map<String, Object> placeholders) {
        return placeholders.entrySet().stream()
                .map(e -> new Replaceable<>(e.getKey(), display(e.getValue())))
                .toArray(Replaceable<?>[]::new);
    }

    /** How a value is shown to players, e.g. "1m 30s" for a {@link Duration}. */
    public static String display(Object value) {
        if (value instanceof Duration d) {
            long seconds = Math.max(0, (d.toMillis() + 999) / 1000);
            long days = seconds / 86400;
            if (days > 0) return days + "d " + (seconds % 86400) / 3600 + "h " + (seconds % 3600) / 60 + "m";
            long h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
            if (h > 0) return h + "h " + m + "m " + s + "s";
            if (m > 0) return m + "m " + s + "s";
            return s + "s";
        }
        return String.valueOf(value);
    }
}
