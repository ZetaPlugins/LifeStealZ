package com.zetaplugins.lifestealz.core.player;

import com.zetaplugins.lifestealz.core.Health;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Ends eliminations after some time. This is independent of the revive limit: it neither counts towards it nor is
 * stopped by it.
 *
 * @param duration     how long an elimination lasts. Zero means until the player is revived.
 * @param returnHealth max health after the elimination is over
 */
public record EliminationTimer(Duration duration, Health returnHealth) {
    public EliminationTimer {
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(returnHealth, "returnHealth");
        if (duration.isNegative()) throw new IllegalArgumentException("duration cannot be negative");
    }

    public boolean isEnabled() {
        return !duration.isZero();
    }

    /** @return time until the elimination is over, or empty if the player isn't eliminated or only a revive ends it */
    public Optional<Duration> left(PlayerRecord player, Instant now) {
        if (!isEnabled() || !player.isEliminated()) return Optional.empty();
        if (!player.isEliminationTimeKnown()) return Optional.of(duration); // starts with the next apply
        Duration left = Duration.between(now, player.eliminatedAt().plus(duration));
        return Optional.of(left.isNegative() ? Duration.ZERO : left);
    }

    /**
     * Brings the player back if their time is over. If it is unknown when they were eliminated, their time starts now.
     *
     * @return the same instance if nothing changed
     */
    public PlayerRecord apply(PlayerRecord player, Instant now) {
        Optional<Duration> left = left(player, now);
        if (left.isEmpty()) return player;
        if (!player.isEliminationTimeKnown()) return player.eliminated(now);
        return left.get().isZero() ? player.withMaxHealth(returnHealth) : player;
    }
}
