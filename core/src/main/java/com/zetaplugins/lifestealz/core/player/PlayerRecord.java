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
 * @param craftedHearts heart items crafted by this player
 * @param craftedRevives revive beacons crafted by this player
 * @param kills         players killed
 * @param firstJoin     first join time, or {@link Instant#EPOCH} if unknown (rows from very old versions)
 */
public record PlayerRecord(
        UUID id,
        String name,
        Health maxHealth,
        int timesRevived,
        int craftedHearts,
        int craftedRevives,
        int kills,
        Instant firstJoin
) {
    public PlayerRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(maxHealth, "maxHealth");
        Objects.requireNonNull(firstJoin, "firstJoin");
        if (timesRevived < 0 || craftedHearts < 0 || craftedRevives < 0 || kills < 0) {
            throw new IllegalArgumentException("Counters cannot be negative");
        }
    }

    /** A brand new player. */
    public static PlayerRecord create(UUID id, String name, Health startHealth, Instant firstJoin) {
        return new PlayerRecord(id, name, startHealth, 0, 0, 0, 0, firstJoin);
    }

    public boolean isEliminated() {
        return maxHealth.isZero();
    }

    public PlayerRecord withName(String name) {
        return new PlayerRecord(id, name, maxHealth, timesRevived, craftedHearts, craftedRevives, kills, firstJoin);
    }

    public PlayerRecord withMaxHealth(Health maxHealth) {
        return new PlayerRecord(id, name, maxHealth, timesRevived, craftedHearts, craftedRevives, kills, firstJoin);
    }

    public PlayerRecord withFirstJoin(Instant firstJoin) {
        return new PlayerRecord(id, name, maxHealth, timesRevived, craftedHearts, craftedRevives, kills, firstJoin);
    }

    public PlayerRecord eliminated() {
        return withMaxHealth(Health.ZERO);
    }

    /** Revive with the given max health and count it towards the revive limit. */
    public PlayerRecord revived(Health reviveHealth) {
        return new PlayerRecord(id, name, reviveHealth, timesRevived + 1, craftedHearts, craftedRevives, kills, firstJoin);
    }

    public PlayerRecord withCraftedHeart() {
        return new PlayerRecord(id, name, maxHealth, timesRevived, craftedHearts + 1, craftedRevives, kills, firstJoin);
    }

    public PlayerRecord withCraftedRevive() {
        return new PlayerRecord(id, name, maxHealth, timesRevived, craftedHearts, craftedRevives + 1, kills, firstJoin);
    }

    public PlayerRecord withKill() {
        return new PlayerRecord(id, name, maxHealth, timesRevived, craftedHearts, craftedRevives, kills + 1, firstJoin);
    }
}
