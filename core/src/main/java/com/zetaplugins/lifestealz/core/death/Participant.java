package com.zetaplugins.lifestealz.core.death;

import com.zetaplugins.lifestealz.core.Health;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Everything the rules need to know about one player in a death.
 *
 * @param maxHealth     the player's current max health
 * @param healthCap     the highest max health this player may reach (config default or a
 *                      {@code lifestealz.maxhearts.<n>} permission)
 * @param inGracePeriod whether the player's grace period is active
 * @param hasBypass     whether the bypass feature is enabled and the player has its permission
 * @param lastHeartGain when this player last gained hearts from a kill, or {@code null} if never
 */
public record Participant(
        UUID id,
        String name,
        Health maxHealth,
        Health healthCap,
        boolean inGracePeriod,
        boolean hasBypass,
        Instant lastHeartGain
) {
    public Participant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(maxHealth, "maxHealth");
        Objects.requireNonNull(healthCap, "healthCap");
    }
}
