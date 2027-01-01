package com.zetaplugins.lifestealz.core.player;

import com.zetaplugins.lifestealz.core.Health;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The persistent data LifeStealZ keeps per player.
 *
 * @param maxHealth     current max health; {@link Health#ZERO} means eliminated
 * @param timesRevived  how often the player has been revived (for the revive limit)
 * @param firstJoin     first join time, or {@link Instant#EPOCH} if unknown (rows from very old versions)
 */
public record PlayerRecord(
        UUID id,
        String name,
        Health maxHealth,
        int timesRevived,
        Instant firstJoin
) {
    public PlayerRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(maxHealth, "maxHealth");
        Objects.requireNonNull(firstJoin, "firstJoin");
        if (timesRevived < 0) throw new IllegalArgumentException("timesRevived cannot be negative");
    }

    /** A brand new player. */
    public static PlayerRecord create(UUID id, String name, Health startHealth, Instant firstJoin) {
        return new PlayerRecord(id, name, startHealth, 0, firstJoin);
    }

    public boolean isEliminated() {
        return maxHealth.isZero();
    }

    public PlayerRecord withName(String name) {
        return new PlayerRecord(id, name, maxHealth, timesRevived, firstJoin);
    }

    public PlayerRecord withMaxHealth(Health maxHealth) {
        return new PlayerRecord(id, name, maxHealth, timesRevived, firstJoin);
    }

    public PlayerRecord withFirstJoin(Instant firstJoin) {
        return new PlayerRecord(id, name, maxHealth, timesRevived, firstJoin);
    }

    public PlayerRecord eliminated() {
        return withMaxHealth(Health.ZERO);
    }

    /** Revive with the given max health and count it towards the revive limit. */
    public PlayerRecord revived(Health reviveHealth) {
        return new PlayerRecord(id, name, reviveHealth, timesRevived + 1, firstJoin);
    }
}
