package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.Health;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

public final class PlayerHealth {
    private PlayerHealth() {}

    public static void setMax(Player player, Health max) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute == null || max.isZero()) return;
        attribute.setBaseValue(max.points());
        if (!player.isDead() && player.getHealth() > max.points()) player.setHealth(max.points());
    }

    public static double max(Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20 : attribute.getValue();
    }

    public static void heal(Player player, Health amount) {
        if (player.isDead()) return;
        player.setHealth(Math.min(player.getHealth() + amount.points(), max(player)));
    }
}
