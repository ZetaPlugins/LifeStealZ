package com.zetaplugins.lifestealz.core.death;

import java.util.List;
import java.util.Objects;

/** Result of {@link DeathResolver}: why the death was handled the way it was, and what to do. */
public record DeathOutcome(Kind kind, List<DeathEffect> effects) {

    public enum Kind {
        /** Hearts aren't lost for this death (disabled in config or region). */
        NO_HEART_LOSS,
        /** A suspected alt kill was blocked. */
        ALT_KILL_PREVENTED,
        /** The victim or killer has the bypass permission. */
        BYPASS,
        /** The victim's grace period protected them. */
        GRACE_PERIOD,
        /** The victim lost hearts to another player. */
        PVP_DEATH,
        /** The victim lost hearts to anything else. */
        NATURAL_DEATH,
        /** The victim ran out of hearts (including {@code RESPAWN} mode). */
        ELIMINATION
    }

    public DeathOutcome {
        Objects.requireNonNull(kind, "kind");
        effects = List.copyOf(effects);
    }

    public <T extends DeathEffect> List<T> effects(Class<T> type) {
        return effects.stream().filter(type::isInstance).map(type::cast).toList();
    }

    public boolean has(Class<? extends DeathEffect> type) {
        return effects.stream().anyMatch(type::isInstance);
    }
}
