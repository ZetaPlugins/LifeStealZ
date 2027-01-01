package com.zetaplugins.lifestealz.plugin.migration;

import com.zetaplugins.lifestealz.plugin.item.ItemType;
import com.zetaplugins.lifestealz.plugin.item.ParticleColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The format of items.yml is the same as in v2, but v2 silently replaced some invalid or missing values that v3 rejects
 * or has another default for. This writes what v2 used instead into the file.
 */
final class V2Items {
    private static final Map<String, Material> MATERIALS = Map.of(
            "decoyMaterial", Material.RED_STAINED_GLASS,
            "innerLaserMaterial", Material.RED_GLAZED_TERRACOTTA,
            "outerLaserMaterial", Material.RED_STAINED_GLASS);

    private V2Items() {}

    /** @param changes receives a description of every change; if there are none, the file is fine as it is */
    static void fix(ConfigurationSection file, Consumer<String> changes) {
        for (String id : file.getKeys(false)) {
            ConfigurationSection item = file.getConfigurationSection(id);
            if (item != null) fix(item, (path, value) -> {
                item.set(path, value);
                changes.accept("items.yml: " + id + "." + path + " has been set to " + value + ", which is what v2 used.");
            });
        }
    }

    private interface Change {
        void set(String path, Object value);
    }

    private static void fix(ConfigurationSection item, Change change) {
        String type = item.getString("customItemType", ItemType.NONE.id());
        if (ItemType.fromId(type).isEmpty()) change.set("customItemType", ItemType.NONE.id());

        if (item.getInt("customHeartValue", 1) < 1) {
            // v3 has no items that take hearts or do nothing when used as a heart.
            if (type.equalsIgnoreCase(ItemType.HEART.id())) change.set("customItemType", ItemType.NON_USABLE.id());
            change.set("customHeartValue", 1);
        }

        for (String path : List.of("craftable", "despawnable")) {
            if (!item.isSet(path)) change.set(path, false);
        }

        if (item.getInt("reviveTime", 30) < 0) change.set("reviveTime", 0);
        if (!isParticleColor(item.getString("particleColor", "RED"))) change.set("particleColor", "WHITE");
        MATERIALS.forEach((path, fallback) -> {
            String name = item.getString(path);
            if (name != null && Material.matchMaterial(name) == null) change.set(path, fallback.name());
        });

        if (item.isConfigurationSection("recipe")) fixRecipe(item, "recipe", change);
        ConfigurationSection recipes = item.getConfigurationSection("recipes");
        if (recipes == null) return;
        for (String id : recipes.getKeys(false)) {
            if (recipes.isConfigurationSection(id)) fixRecipe(item, "recipes." + id, change);
        }
    }

    /** v2 ignored additional ingredients, and the whole recipe if the item isn't craftable. */
    private static void fixRecipe(ConfigurationSection item, String recipe, Change change) {
        for (String row : List.of("rowOne", "rowTwo", "rowThree")) {
            String path = recipe + "." + row;
            List<String> slots = new ArrayList<>(item.getStringList(path));
            if (slots.size() == 3) continue;
            while (slots.size() < 3) slots.add("AIR");
            change.set(path, List.copyOf(slots.subList(0, 3)));
        }
    }

    private static boolean isParticleColor(String name) {
        try {
            ParticleColor.valueOf(name.toUpperCase(Locale.ROOT));
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
