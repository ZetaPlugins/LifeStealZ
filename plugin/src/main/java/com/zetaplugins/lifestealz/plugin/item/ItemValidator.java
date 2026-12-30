package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.plugin.item.recipe.Ingredient;
import org.bukkit.Material;

/** Checks the parts of items.yml that depend on the server's registries and tags. */
public final class ItemValidator {
    private ItemValidator() {}

    /** @throws IllegalArgumentException with a message fit for the console if a value is invalid */
    public static void validate(ItemCatalog catalog) {
        for (CustomItem item : catalog.all()) {
            if (!item.material().isItem() || item.material().isAir()) {
                throw ItemParser.invalid(item.id() + ".material", item.material() + " is not an item");
            }
            item.sound().ifPresent(sound -> {
                if (Sounds.find(sound.sound()).isEmpty()) {
                    throw ItemParser.invalid(item.id() + ".sound.sound", "unknown sound '" + sound.sound() + "'");
                }
            });
            requireBlock(item, "decoyMaterial", item.beacon().decoy());
            requireBlock(item, "innerLaserMaterial", item.beacon().innerLaser());
            requireBlock(item, "outerLaserMaterial", item.beacon().outerLaser());
            if (item.craftable()) item.recipes().forEach(recipe -> validate(item, recipe, catalog));
        }
    }

    private static void validate(CustomItem item, CustomItem.Recipe recipe, ItemCatalog catalog) {
        String path = item.id() + ".recipes." + recipe.id();
        boolean empty = true;
        for (String slot : recipe.slots()) {
            try {
                empty &= Ingredient.parse(slot, catalog) instanceof Ingredient.Empty;
            } catch (IllegalArgumentException e) {
                throw ItemParser.invalid(path, e.getMessage());
            }
        }
        if (empty) throw ItemParser.invalid(path, "has no ingredients");
    }

    private static void requireBlock(CustomItem item, String key, Material material) {
        if (!material.isBlock()) throw ItemParser.invalid(item.id() + "." + key, material + " is not a block");
    }
}
