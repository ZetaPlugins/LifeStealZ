package com.zetaplugins.lifestealz.plugin.session;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class Inventories {
    private Inventories() {}

    /** Drops what doesn't fit into the inventory. */
    public static void give(Player player, ItemStack item, int amount) {
        for (int left = amount; left > 0; left -= item.getMaxStackSize()) {
            ItemStack stack = item.asQuantity(Math.min(left, item.getMaxStackSize()));
            player.getInventory().addItem(stack).values()
                    .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
    }

    public static boolean hasSpaceFor(Player player, ItemStack item, int amount) {
        int space = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.isEmpty()) space += item.getMaxStackSize();
            else if (stack.isSimilar(item)) space += Math.max(0, item.getMaxStackSize() - stack.getAmount());
        }
        return space >= amount;
    }

    public static void dropEverything(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        player.getInventory().clear();
        for (ItemStack item : contents) {
            if (item != null && !item.isEmpty()) player.getWorld().dropItem(player.getLocation(), item);
        }
    }
}
