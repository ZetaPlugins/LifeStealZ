package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Map;

/** Keeps custom items from being used as if they were their plain material. */
@EventListener
public final class ItemProtectionListener implements Listener {
    private final ItemStacks stacks;
    private final SettingsService settings;
    private final Messages messages;

    public ItemProtectionListener(ItemStacks stacks, SettingsService settings, Messages messages) {
        this.stacks = stacks;
        this.settings = settings;
        this.messages = messages;
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (result == null || stacks.isCustom(result)) return;
        if (containsCustom(event.getInventory().getMatrix())) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafterCraft(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Crafter crafter
                && containsCustom(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPrepareGrindstone(PrepareGrindstoneEvent event) {
        if (containsCustom(event.getInventory().getStorageContents())) event.setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlaceInItemFrame(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof ItemFrame frame) || !frame.getItem().isEmpty()) return;
        if (!settings.get().items().preventInItemFrames()) return;
        if (!stacks.isCustom(event.getPlayer().getInventory().getItem(event.getHand()))) return;
        event.setCancelled(true);
        messages.send(event.getPlayer(), "itemFramesDisabled", Map.of());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        Item entity = event.getEntity();
        ItemStack stack = entity.getItemStack();
        if (!stacks.isCustom(stack)) return;
        if (!stacks.isDespawnable(stack)) entity.setUnlimitedLifetime(true);
        if (stacks.isInvulnerable(stack)) entity.setInvulnerable(true);
    }

    private boolean containsCustom(ItemStack[] items) {
        return Arrays.stream(items).anyMatch(stacks::isCustom);
    }
}
