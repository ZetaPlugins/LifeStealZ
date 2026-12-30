package com.zetaplugins.lifestealz.plugin.death;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;

/** The Bukkit side of one death, needed to carry out effects (locations, the death message). */
record DeathScene(PlayerDeathEvent event, Player victim, Player killer) {
    Location victimLocation() {
        return victim.getLocation();
    }

    Location killerLocation() {
        return killer != null ? killer.getLocation() : victim.getLocation();
    }
}
