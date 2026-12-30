package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemAccess;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.session.Inventories;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The item that revives a player instantly. */
@Service
public final class ReviveItem {
    private final Revivals revivals;
    private final ItemStacks stacks;
    private final ItemAccess access;

    public ReviveItem(Revivals revivals, ItemStacks stacks, ItemAccess access) {
        this.revivals = revivals;
        this.stacks = stacks;
        this.access = access;
    }

    public void use(Player player, CustomItem item) {
        if (access.check(player, item)) revivals.openMenu(player, (p, target) -> revive(p, target, item));
    }

    private void revive(Player player, PlayerRecord target, CustomItem item) {
        player.closeInventory();
        if (!access.check(player, item)) return;
        // Taken before the revive, so that one item can't be spent on two players at once.
        ItemStack spent = takeOne(player, item);
        if (spent == null) return;
        revivals.revive(player, target.id(), null, revived -> {
            if (revived) player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
            else giveBack(player, spent);
        });
    }

    private ItemStack takeOne(Player player, CustomItem item) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack stack = contents[slot];
            if (stacks.find(stack).filter(found -> found.id().equals(item.id())).isEmpty()) continue;
            ItemStack one = stack.asOne();
            stack.setAmount(stack.getAmount() - 1);
            player.getInventory().setItem(slot, stack);
            return one;
        }
        return null;
    }

    private static void giveBack(Player player, ItemStack item) {
        if (player.isOnline()) {
            Inventories.give(player, item, 1);
        } else {
            player.getWorld().dropItem(player.getLocation(), item);
        }
    }
}
