package com.zetaplugins.lifestealz.core.player;

import com.zetaplugins.lifestealz.core.Health;

import java.util.Objects;
import java.util.Optional;

/** A manual change to a player's max health, as made by an admin. */
public record HeartAdjustment(Operation operation, Health amount) {
    public enum Operation { ADD, SET, REMOVE }

    public enum Rejection {
        /** The player would be left without hearts; eliminating is a separate action. */
        NO_HEARTS_LEFT,
        ABOVE_CAP
    }

    public HeartAdjustment {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(amount, "amount");
    }

    /**
     * @param cap the most the player may end up with by adding or setting, or empty for no limit
     * @return why the adjustment is not allowed, or empty if it is
     */
    public Optional<Rejection> check(Health current, Optional<Health> cap) {
        if (operation == Operation.REMOVE) {
            return current.isAtMost(amount) ? Optional.of(Rejection.NO_HEARTS_LEFT) : Optional.empty();
        }
        Health result = applyTo(current);
        if (result.isZero()) return Optional.of(Rejection.NO_HEARTS_LEFT);
        return cap.filter(result::isGreaterThan).map(c -> Rejection.ABOVE_CAP);
    }

    /** @throws IllegalArgumentException if more would be removed than the player has; see {@link #check} */
    public Health applyTo(Health current) {
        return switch (operation) {
            case ADD -> current.plus(amount);
            case SET -> amount;
            case REMOVE -> current.minus(amount);
        };
    }
}
