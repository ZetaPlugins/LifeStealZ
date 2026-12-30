package com.zetaplugins.lifestealz.plugin.item.menu;

import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.item.recipe.Ingredient;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shows one recipe. Slots that accept several materials cycle through them. */
public final class RecipeMenu extends Menu {
    private static final int[] INGREDIENT_SLOTS = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private static final int RESULT_SLOT = 24;
    private static final int CLOSE_SLOT = 40;
    private static final long CYCLE_TICKS = 20;

    private final Map<Integer, List<Material>> cycling = new HashMap<>();
    private BukkitTask cycleTask;
    private int step;

    public RecipeMenu(JavaPlugin plugin, Messages messages, ItemStacks stacks, ItemCatalog catalog, CustomItem item,
                      CustomItem.Recipe recipe) {
        super(5, messages.component("recipeInventoryTitle", Map.of()));
        for (int slot = 0; slot < getInventory().getSize(); slot++) getInventory().setItem(slot, filler());

        for (int i = 0; i < INGREDIENT_SLOTS.length; i++) {
            int slot = INGREDIENT_SLOTS[i];
            getInventory().setItem(slot, switch (Ingredient.parse(recipe.slots().get(i), catalog)) {
                case Ingredient.Empty ignored -> null;
                case Ingredient.Custom custom -> stacks.create(custom.item());
                case Ingredient.Materials materials -> {
                    if (materials.options().size() > 1) cycling.put(slot, materials.options());
                    yield new ItemStack(materials.options().getFirst());
                }
            });
        }
        getInventory().setItem(RESULT_SLOT, stacks.create(item));
        getInventory().setItem(CLOSE_SLOT, button(Material.BARRIER, messages.component("closeBtn", Map.of()), "close"));

        if (!cycling.isEmpty()) {
            cycleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::cycle, CYCLE_TICKS, CYCLE_TICKS);
        }
    }

    private void cycle() {
        step++;
        cycling.forEach((slot, options) ->
                getInventory().setItem(slot, new ItemStack(options.get(step % options.size()))));
    }

    @Override
    protected void onClick(Player player, int slot) {
        if (slot == CLOSE_SLOT) player.closeInventory();
    }

    @Override
    protected void onClose() {
        if (cycleTask != null) cycleTask.cancel();
    }
}
