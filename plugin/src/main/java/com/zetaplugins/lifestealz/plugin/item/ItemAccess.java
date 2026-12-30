package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.entity.Player;

import java.util.Map;

@Service
public final class ItemAccess {
    private final Messages messages;

    public ItemAccess(Messages messages) {
        this.messages = messages;
    }

    /** Whether the player may use the item where they are. If not, they are told why. */
    public boolean check(Player player, CustomItem item) {
        if (!item.isAllowedIn(player.getWorld().getName())) {
            messages.send(player, "noItemUseInWorld", Map.of());
            return false;
        }
        if (!item.isAllowedFor(player)) {
            messages.send(player, "noPermissionError", Map.of());
            return false;
        }
        return true;
    }
}
