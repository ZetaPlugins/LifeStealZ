package com.zetaplugins.lifestealz.plugin.item.menu;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import com.zetaplugins.lifestealz.plugin.item.ItemStacks;

/** An inventory used as a menu. Nothing can be moved in or out of it; see {@link MenuListener}. */
public abstract class Menu implements InventoryHolder {
    private final Inventory inventory;

    protected Menu(int rows, Component title) {
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }

    public final void open(Player player) {
        player.openInventory(inventory);
    }

    /** Called one tick after a click on a slot of this menu, if it is still open. */
    protected abstract void onClick(Player player, int slot);

    protected void onClose() {}

    /** @param model name for resource packs, or null */
    protected static ItemStack button(Material material, Component name, String model) {
        ItemStack stack = new ItemStack(material);
        stack.editMeta(meta -> {
            meta.displayName(name);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            if (model != null) ItemStacks.setModel(meta, model, 0);
        });
        return stack;
    }

    protected static ItemStack filler() {
        return button(Material.GRAY_STAINED_GLASS_PANE, Component.space(), null);
    }
}
