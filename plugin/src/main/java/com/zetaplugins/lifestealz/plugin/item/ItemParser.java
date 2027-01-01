package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.item.HeartUse;
import com.zetaplugins.lifestealz.plugin.pack.PackTextures;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads items.yml, whose format is the same as in v2. Only checks what doesn't need a running server;
 * see {@code ItemValidator} for the rest.
 */
public final class ItemParser {
    /** Ids are part of recipe keys and permissions. */
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]+");

    private ItemParser() {}

    /** @throws IllegalArgumentException with a message fit for the console if a value is invalid */
    public static ItemCatalog parse(ConfigurationSection file) {
        List<CustomItem> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String id : file.getKeys(false)) {
            ConfigurationSection section = file.getConfigurationSection(id);
            if (section == null) throw invalid(id, "must be a section");
            if (!ID.matcher(id).matches()) throw invalid(id, "item ids may only contain letters, digits, '_' and '-'");
            if (!seen.add(id.toLowerCase(Locale.ROOT))) throw invalid(id, "there is another item with this id");
            items.add(parseItem(id, section));
        }
        // Also what is left of a file that isn't valid YAML; Bukkit has already logged the details then.
        if (items.isEmpty()) throw new IllegalArgumentException("items.yml: there are no items, or the file is not valid YAML");
        return new ItemCatalog(items);
    }

    private static CustomItem parseItem(String id, ConfigurationSection s) {
        String typeName = s.getString("customItemType", ItemType.NONE.id());
        ItemType type = ItemType.fromId(typeName)
                .orElseThrow(() -> invalid(id + ".customItemType", "unknown type '" + typeName + "'"));

        return new CustomItem(
                id,
                s.getString("name", id),
                List.copyOf(s.getStringList("lore")),
                // Only beacons can store which item they were placed from.
                type == ItemType.REVIVE_BEACON ? Material.BEACON : material(id, s, "material", "NETHER_STAR"),
                s.getBoolean("enchanted", false),
                s.getInt("customModelId", 0),
                texture(id, s, type),
                type,
                heart(id, s),
                beacon(id, s),
                s.getBoolean("requirePermission", false),
                s.getBoolean("craftable", true),
                recipes(id, s),
                s.getBoolean("invulnerable", false),
                s.getBoolean("despawnable", true),
                List.copyOf(s.getStringList("whitelistedWorlds")),
                sound(id, s));
    }

    private static Optional<NamespacedKey> texture(String id, ConfigurationSection s, ItemType type) {
        try {
            return PackTextures.parse(s.getString("texture", PackTextures.NONE), type);
        } catch (IllegalArgumentException e) {
            throw invalid(id + ".texture", e.getMessage());
        }
    }

    private static HeartUse heart(String id, ConfigurationSection s) {
        int value = s.getInt("customHeartValue", 1);
        if (value < 1) throw invalid(id + ".customHeartValue", "must be at least 1");
        int max = s.getInt("maxHearts", -1);
        return new HeartUse(
                Health.ofHearts(value),
                Health.ofHearts(Math.max(0, s.getInt("minHearts", 0))),
                max < 0 ? Optional.empty() : Optional.of(Health.ofHearts(max)));
    }

    private static CustomItem.Beacon beacon(String id, ConfigurationSection s) {
        int seconds = s.getInt("reviveTime", 30);
        if (seconds < 0) throw invalid(id + ".reviveTime", "must be at least 0");
        String color = s.getString("particleColor", "RED");
        ParticleColor particleColor;
        try {
            particleColor = ParticleColor.valueOf(color.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw invalid(id + ".particleColor", "unknown color '" + color + "'");
        }
        return new CustomItem.Beacon(
                seconds,
                s.getBoolean("allowBreakingBeaconWhileReviving", true),
                material(id, s, "decoyMaterial", "RED_STAINED_GLASS"),
                s.getBoolean("showEnchantParticles", true),
                s.getBoolean("showLaser", true),
                material(id, s, "innerLaserMaterial", "RED_GLAZED_TERRACOTTA"),
                material(id, s, "outerLaserMaterial", "RED_STAINED_GLASS"),
                s.getBoolean("showParticleRing", true),
                particleColor);
    }

    private static List<CustomItem.Recipe> recipes(String id, ConfigurationSection s) {
        ConfigurationSection single = s.getConfigurationSection("recipe");
        if (single != null) return List.of(recipe(id + ".recipe", "default", single));

        ConfigurationSection section = s.getConfigurationSection("recipes");
        if (section == null) return List.of();
        List<CustomItem.Recipe> recipes = new ArrayList<>();
        for (String recipeId : section.getKeys(false)) {
            String path = id + ".recipes." + recipeId;
            ConfigurationSection recipe = section.getConfigurationSection(recipeId);
            if (recipe == null) throw invalid(path, "must be a section");
            if (!ID.matcher(recipeId).matches()) throw invalid(path, "recipe ids may only contain letters, digits, '_' and '-'");
            recipes.add(recipe(path, recipeId, recipe));
        }
        return List.copyOf(recipes);
    }

    private static CustomItem.Recipe recipe(String path, String recipeId, ConfigurationSection s) {
        List<String> slots = new ArrayList<>(9);
        for (String row : List.of("rowOne", "rowTwo", "rowThree")) {
            List<String> ingredients = s.getStringList(row);
            if (ingredients.size() != 3) throw invalid(path + "." + row, "must have exactly 3 entries (use \"AIR\" for empty slots)");
            slots.addAll(ingredients);
        }
        return new CustomItem.Recipe(recipeId, List.copyOf(slots));
    }

    private static Optional<CustomItem.UseSound> sound(String id, ConfigurationSection s) {
        if (!s.getBoolean("sound.enabled", false)) return Optional.empty();
        String sound = s.getString("sound.sound");
        if (sound == null) throw invalid(id + ".sound.sound", "is missing");
        return Optional.of(new CustomItem.UseSound(sound,
                (float) s.getDouble("sound.volume", 1), (float) s.getDouble("sound.pitch", 1)));
    }

    private static Material material(String id, ConfigurationSection s, String key, String fallback) {
        String name = s.getString(key, fallback);
        Material material = Material.matchMaterial(name);
        if (material == null) throw invalid(id + "." + key, "unknown material '" + name + "'");
        return material;
    }

    public static IllegalArgumentException invalid(String path, String problem) {
        return new IllegalArgumentException("items.yml: " + path + ": " + problem);
    }
}
