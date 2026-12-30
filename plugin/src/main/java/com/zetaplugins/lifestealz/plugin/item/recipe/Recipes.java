package com.zetaplugins.lifestealz.plugin.item.recipe;

import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/** Registers the crafting recipes of all craftable items with the server. */
@Service(eagerlyLoad = true)
public final class Recipes {
    private final JavaPlugin plugin;
    private final SettingsService settings;
    private final ItemStacks stacks;
    private final List<NamespacedKey> registered = new ArrayList<>();

    public Recipes(JavaPlugin plugin, SettingsService settings, ItemStacks stacks) {
        this.plugin = plugin;
        this.settings = settings;
        this.stacks = stacks;
    }

    /** Replaces all recipes with those of the current settings. */
    @PostConstruct
    public void register() {
        registered.forEach(key -> Bukkit.removeRecipe(key, false));
        registered.clear();

        ItemCatalog catalog = settings.get().items().catalog();
        for (CustomItem item : catalog.all()) {
            if (!item.craftable()) continue;
            for (CustomItem.Recipe recipe : item.recipes()) {
                ShapedRecipe shaped = shaped(item, recipe, catalog);
                Bukkit.removeRecipe(shaped.getKey(), false); // left over if the plugin was reloaded
                Bukkit.addRecipe(shaped, false);
                registered.add(shaped.getKey());
            }
        }
        Bukkit.updateRecipes();
    }

    private ShapedRecipe shaped(CustomItem item, CustomItem.Recipe recipe, ItemCatalog catalog) {
        ShapedRecipe shaped = new ShapedRecipe(
                new NamespacedKey(plugin, "recipe_" + item.id() + "_" + recipe.id()), stacks.create(item));

        List<RecipeChoice> choices = recipe.slots().stream()
                .map(slot -> choice(Ingredient.parse(slot, catalog))).toList();
        StringBuilder shape = new StringBuilder();
        for (int i = 0; i < choices.size(); i++) shape.append(choices.get(i) == null ? ' ' : (char) ('A' + i));
        shaped.shape(shape.substring(0, 3), shape.substring(3, 6), shape.substring(6, 9));
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i) != null) shaped.setIngredient((char) ('A' + i), choices.get(i));
        }
        return shaped;
    }

    private RecipeChoice choice(Ingredient ingredient) {
        return switch (ingredient) {
            case Ingredient.Empty ignored -> null;
            case Ingredient.Custom custom -> new RecipeChoice.ExactChoice(stacks.create(custom.item()));
            case Ingredient.Materials materials -> new RecipeChoice.MaterialChoice(materials.options());
        };
    }
}
