package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

/** Updates the texture of items from before a config change as soon as a player gets to see them. */
@EventListener
public final class ItemModelListener implements Listener {
    private final ItemStacks stacks;
    private final ItemModels models;

    public ItemModelListener(ItemStacks stacks, ItemModels models) {
        this.stacks = stacks;
        this.models = models;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        models.update(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        models.update(event.getInventory());
    }

    /** Before the item is merged into the inventory, so that it stacks. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPickup(PlayerAttemptPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();
        if (stacks.updateModel(stack)) event.getItem().setItemStack(stack);
    }
}
