package com.zetaplugins.lifestealz.plugin.item.recipe;

import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** One slot of a recipe in items.yml. */
public sealed interface Ingredient {
    record Empty() implements Ingredient {}

    record Custom(CustomItem item) implements Ingredient {}

    /** Any of these materials: a single one, or the contents of a tag. */
    record Materials(List<Material> options) implements Ingredient {}

    /**
     * @param raw {@code AIR} or {@code empty}, a {@code #tag}, the id of a custom item, or a material
     * @throws IllegalArgumentException if it is none of these
     */
    static Ingredient parse(String raw, ItemCatalog catalog) {
        if (raw.equalsIgnoreCase("AIR") || raw.equalsIgnoreCase("empty")) return new Empty();
        if (raw.startsWith("#")) return new Materials(tag(raw));

        Optional<CustomItem> custom = catalog.findIgnoreCase(raw);
        if (custom.isPresent()) return new Custom(custom.get());

        Material material = Material.matchMaterial(raw);
        if (material == null || !material.isItem()) {
            throw new IllegalArgumentException("'" + raw + "' is neither a material, a custom item nor a tag");
        }
        return new Materials(List.of(material));
    }

    private static List<Material> tag(String raw) {
        NamespacedKey key = NamespacedKey.fromString(raw.substring(1).toLowerCase(Locale.ROOT));
        if (key != null) {
            for (String registry : List.of(Tag.REGISTRY_BLOCKS, Tag.REGISTRY_ITEMS)) {
                Tag<Material> tag = Bukkit.getTag(registry, key, Material.class);
                if (tag == null) continue;
                // Block tags may contain blocks that don't exist as an item, such as wall signs.
                List<Material> items = tag.getValues().stream().filter(m -> m.isItem() && !m.isAir())
                        .sorted(Comparator.naturalOrder()).toList();
                if (!items.isEmpty()) return items;
            }
        }
        throw new IllegalArgumentException("there is no block or item tag '" + raw + "'");
    }
}
