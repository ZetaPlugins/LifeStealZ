package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Gives items that already exist the texture from the current settings. Otherwise they would neither stack
 * nor craft with new ones, and would show as a missing model once the resource pack is turned off.
 */
@Service
public final class ItemModels {
    private final ItemStacks stacks;

    public ItemModels(ItemStacks stacks) {
        this.stacks = stacks;
    }

    public void update(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (stacks.updateModel(contents[slot])) inventory.setItem(slot, contents[slot]);
        }
    }

    public void update(Player player) {
        update(player.getInventory());
        update(player.getEnderChest());
        ItemStack cursor = player.getItemOnCursor();
        if (stacks.updateModel(cursor)) player.setItemOnCursor(cursor);
    }

    /** Everything players can see in an inventory right now; the rest follows once it is opened. */
    public void updateOnline() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            update(player);
            update(player.getOpenInventory().getTopInventory());
        }
    }
}
