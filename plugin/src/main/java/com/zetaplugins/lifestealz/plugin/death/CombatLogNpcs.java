package com.zetaplugins.lifestealz.plugin.death;

import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;

import java.util.Optional;
import java.util.UUID;

/** The NPCs PvPManager leaves behind for players who log out during combat. */
final class CombatLogNpcs {
    /** Set by PvPManager. Its value is the UUID of the player who logged out. */
    private static final String OWNER_METADATA = "combat_log_npc";

    private CombatLogNpcs() {}

    /** @return the player the NPC stands in for, or empty if this isn't a combat-log NPC */
    static Optional<UUID> owner(Player player) {
        return player.getMetadata(OWNER_METADATA).stream()
                .map(MetadataValue::value)
                .filter(UUID.class::isInstance)
                .map(UUID.class::cast)
                .findFirst();
    }
}
