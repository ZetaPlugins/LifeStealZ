package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.plugin.item.revive.ReviveItem;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Optional;

@EventListener
public final class ItemUseListener implements Listener {
    private final ItemStacks stacks;
    private final HeartConsumer hearts;
    private final ReviveItem reviveItem;

    public ItemUseListener(ItemStacks stacks, HeartConsumer hearts, ReviveItem reviveItem) {
        this.stacks = stacks;
        this.hearts = hearts;
        this.reviveItem = reviveItem;
    }

    // Clicks into the air count as cancelled from the start, so ignoreCancelled can't be used here.
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) return;
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        Optional<CustomItem> used = stacks.find(event.getItem());
        if (hand == null || used.isEmpty()) return;

        ItemType type = used.get().type();
        if (type == ItemType.NONE || type == ItemType.REVIVE_BEACON) return;
        event.setCancelled(true);
        // The client clicks with both hands; one click must not use two items.
        if (hand == EquipmentSlot.OFF_HAND && stacks.isCustom(player.getInventory().getItemInMainHand())) return;

        if (type == ItemType.HEART) hearts.consume(player, hand, used.get());
        else if (type == ItemType.REVIVE) reviveItem.use(player, used.get());
    }
}
