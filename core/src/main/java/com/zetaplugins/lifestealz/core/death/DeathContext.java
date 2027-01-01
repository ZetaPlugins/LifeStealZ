package com.zetaplugins.lifestealz.core.death;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Input to {@link DeathResolver}: a snapshot of one player death.
 *
 * @param victim               the player who died (for combat-log NPCs: the player they stand in for)
 * @param killer               the killing player, or {@code null} for a natural death; a player
 *                             killing themselves counts as a natural death
 * @param now                  the time of death, used for cooldowns
 * @param heartLossAllowedHere {@code false} if a region (e.g. a WorldGuard flag) disables heart loss
 * @param sameAddress          whether victim and killer connect from the same IP address
 */
public record DeathContext(
        Participant victim,
        Participant killer,
        Instant now,
        boolean heartLossAllowedHere,
        boolean sameAddress
) {
    public DeathContext {
        Objects.requireNonNull(victim, "victim");
        Objects.requireNonNull(now, "now");
        if (killer != null && killer.id().equals(victim.id())) killer = null;
        if (killer == null) sameAddress = false;
    }

    public static DeathContext natural(Participant victim, Instant now) {
        return new DeathContext(victim, null, now, true, false);
    }

    public static DeathContext pvp(Participant victim, Participant killer, Instant now) {
        return new DeathContext(victim, killer, now, true, false);
    }

    public boolean isPvp() {
        return killer != null;
    }

    public Optional<Participant> optionalKiller() {
        return Optional.ofNullable(killer);
    }
}
