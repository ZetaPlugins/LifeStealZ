package com.zetaplugins.lifestealz.plugin.migration;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Converts the config files of v2 on the first start with v3. Everything else v2 has stored can be used as it is: the
 * database (see {@code SchemaMigrator}), the language files, and the tags on items and placed beacons.
 */
public final class V2Migration {
    private static final String CONFIG = "config.yml";
    private static final String ITEMS = "items.yml";
    private static final String STORAGE = "storage.yml";

    private final Path folder;
    private final YamlConfiguration defaults;
    private final Logger logger;

    /** @param defaults the config.yml of v3 */
    V2Migration(Path folder, YamlConfiguration defaults, Logger logger) {
        this.folder = folder;
        this.defaults = defaults;
        this.logger = logger;
    }

    /**
     * Call this while the plugin is loading, before anything reads the files. If it fails, they are still in the old
     * format, which {@code SettingsService} refuses to load.
     */
    public static void run(JavaPlugin plugin) {
        try (Reader config = new InputStreamReader(plugin.getResource(CONFIG), StandardCharsets.UTF_8)) {
            new V2Migration(plugin.getDataFolder().toPath(), YamlConfiguration.loadConfiguration(config), plugin.getLogger()).run();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not convert the config files of LifeStealZ v2", e);
        }
    }

    /** @return whether there was something to convert */
    boolean run() throws IOException {
        YamlConfiguration v2 = read(CONFIG);
        if (v2 == null || !V2Config.isV2(v2)) return false;

        logger.info("Converting the config files of LifeStealZ v2...");
        List<String> warnings = new ArrayList<>();

        YamlConfiguration items = read(ITEMS);
        boolean itemsChanged = false;
        if (items != null) {
            int before = warnings.size();
            V2Items.fix(items, warnings::add);
            itemsChanged = warnings.size() > before;
        }
        YamlConfiguration storage = read(STORAGE);
        boolean storageChanged = storage != null && fixStorage(storage, warnings);
        V2Config.convert(v2, defaults, items == null ? List.of() : items.getKeys(false), warnings::add);
        if (hasAddons()) warnings.add("Addons for v2 no longer work. The ones in the \"addons\" folder won't be loaded.");

        Path backup = backUp();
        if (itemsChanged) write(ITEMS, items);
        if (storageChanged) write(STORAGE, storage);
        write(CONFIG, defaults); // last, because this marks the conversion as done

        logger.info("Your settings have been converted. The old files are in " + backup + ".");
        if (!warnings.isEmpty()) {
            logger.warning("Some things are different than in v2:");
            warnings.forEach(warning -> logger.warning("- " + warning));
        }
        return true;
    }

    /** v2 accepted any type for these values and used SQLite if it didn't know the storage type. */
    private static boolean fixStorage(ConfigurationSection storage, List<String> warnings) {
        boolean changed = false;
        for (String path : List.of("host", "database", "username", "password")) {
            if (!storage.isSet(path) || storage.isString(path)) continue;
            storage.set(path, storage.getString(path));
            changed = true;
        }
        if (storage.isString("port")) {
            try {
                storage.set("port", Integer.parseInt(storage.getString("port").trim()));
                changed = true;
            } catch (NumberFormatException e) {
                // Only matters for MySQL, which didn't work in v2 either then.
            }
        }
        String type = storage.getString("type", "SQLite");
        if (!List.of("sqlite", "mysql", "mariadb").contains(type.toLowerCase(Locale.ROOT))) {
            storage.set("type", "SQLite");
            warnings.add("storage.yml: the unknown type '" + type + "' has been set to SQLite, which is what v2 used.");
            changed = true;
        }
        return changed;
    }

    private boolean hasAddons() throws IOException {
        Path addons = folder.resolve("addons");
        if (!Files.isDirectory(addons)) return false;
        try (Stream<Path> files = Files.list(addons)) {
            return files.anyMatch(file -> file.toString().endsWith(".jar"));
        }
    }

    /** @return null if the file doesn't exist or isn't valid YAML, which is reported when it is loaded for real */
    private YamlConfiguration read(String name) throws IOException {
        Path file = folder.resolve(name);
        if (!Files.exists(file)) return null;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
            return yaml;
        } catch (InvalidConfigurationException e) {
            return null;
        }
    }

    /** Never replaces an older backup. */
    private Path backUp() throws IOException {
        Path backup = folder.resolve("v2-backup");
        for (int i = 2; Files.exists(backup); i++) backup = folder.resolve("v2-backup-" + i);
        Files.createDirectory(backup);
        for (String name : List.of(CONFIG, ITEMS, STORAGE)) {
            if (Files.exists(folder.resolve(name))) Files.copy(folder.resolve(name), backup.resolve(name));
        }
        return backup;
    }

    /** Never leaves a half-written file behind. */
    private void write(String name, YamlConfiguration yaml) throws IOException {
        Path temporary = folder.resolve(name + ".tmp");
        Files.writeString(temporary, yaml.saveToString());
        Files.move(temporary, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
    }
}
