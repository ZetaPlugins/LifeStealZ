package com.zetaplugins.lifestealz.plugin.death;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;

/** The Bukkit side of one death, needed to carry out effects (locations, the death message). */
record DeathScene(PlayerDeathEvent event, Location victimLocation, Location killerLocation) {
    /** @param killer null if there is none */
    static DeathScene of(PlayerDeathEvent event, Player killer) {
        Location victim = event.getPlayer().getLocation();
        return new DeathScene(event, victim, killer != null ? killer.getLocation() : victim);
    }
}
