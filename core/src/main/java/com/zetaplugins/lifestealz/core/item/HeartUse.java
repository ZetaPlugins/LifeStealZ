package com.zetaplugins.lifestealz.core.item;

import com.zetaplugins.lifestealz.core.Health;

import java.util.Objects;
import java.util.Optional;

/**
 * What consuming a heart item does and which players may do so.
 *
 * @param value   max health gained
 * @param minimum the player needs at least this much max health
 * @param maximum the player must be below this max health, or empty if only their cap counts
 */
public record HeartUse(Health value, Health minimum, Optional<Health> maximum) {
    public enum Rejection { ABOVE_CAP, BELOW_ITEM_MINIMUM, ITEM_MAXIMUM_REACHED }

    public HeartUse {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(minimum, "minimum");
        Objects.requireNonNull(maximum, "maximum");
    }

    /** @param cap the most max health the player may have */
    public Optional<Rejection> check(Health current, Health cap) {
        if (current.plus(value).isGreaterThan(cap)) return Optional.of(Rejection.ABOVE_CAP);
        if (minimum.isGreaterThan(current)) return Optional.of(Rejection.BELOW_ITEM_MINIMUM);
        if (maximum.isPresent() && maximum.get().isAtMost(current)) return Optional.of(Rejection.ITEM_MAXIMUM_REACHED);
        return Optional.empty();
    }
}
