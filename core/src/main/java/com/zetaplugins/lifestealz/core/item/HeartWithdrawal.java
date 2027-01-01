package com.zetaplugins.lifestealz.core.item;

import com.zetaplugins.lifestealz.core.Health;

import java.util.Objects;

/**
 * Decides whether players may turn their own hearts into items.
 *
 * @param minRemaining     hearts a player must have left afterwards
 * @param eliminatedAt     a player left with this max health or less is eliminated
 * @param allowElimination whether players may eliminate themselves this way
 */
public record HeartWithdrawal(int minRemaining, Health eliminatedAt, boolean allowElimination) {
    public enum Verdict { ALLOWED, LESS_THAN_ONE, TOO_FEW_REMAINING, ELIMINATES, ELIMINATION_FORBIDDEN }

    public HeartWithdrawal {
        Objects.requireNonNull(eliminatedAt, "eliminatedAt");
        if (minRemaining < 0) throw new IllegalArgumentException("minRemaining must be at least 0");
    }

    public Verdict check(Health current, int hearts) {
        if (hearts < 1) return Verdict.LESS_THAN_ONE;
        if (current.hearts() - hearts < minRemaining) return Verdict.TOO_FEW_REMAINING;
        if (!current.minus(Health.ofHearts(hearts)).isAtMost(eliminatedAt)) return Verdict.ALLOWED;
        return allowElimination ? Verdict.ELIMINATES : Verdict.ELIMINATION_FORBIDDEN;
    }
}
