package com.zetaplugins.lifestealz.core.settings;

import com.zetaplugins.lifestealz.core.Health;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Immutable snapshot of every setting the game rules depend on.
 */
public record LifestealSettings(
        HeartLimits hearts,
        DeathRules death,
        EliminationRules elimination,
        HeartGainCooldown heartGainCooldown,
        AntiAlt antiAlt,
        Protection gracePeriod,
        Protection bypass
) {
    public LifestealSettings {
        Objects.requireNonNull(hearts, "hearts");
        Objects.requireNonNull(death, "death");
        Objects.requireNonNull(elimination, "elimination");
        Objects.requireNonNull(heartGainCooldown, "heartGainCooldown");
        Objects.requireNonNull(antiAlt, "antiAlt");
        Objects.requireNonNull(gracePeriod, "gracePeriod");
        Objects.requireNonNull(bypass, "bypass");
    }

    /**
     * @param start  max health of a new player
     * @param max    default cap a player can reach (permissions may override it per player)
     * @param revive max health after being revived or respawned via {@link EliminationMode#RESPAWN}
     * @param min    a player whose max health would drop to this or below is eliminated
     */
    public record HeartLimits(Health start, Health max, Health revive, Health min) {}

    /**
     * @param lossOnPlayerKill    health lost when killed by another player
     * @param lossOnNaturalDeath  health lost on any other death
     * @param loseHeartsToPlayers whether PvP deaths cost hearts at all
     * @param loseHeartsToNature  whether non-PvP deaths cost hearts at all
     * @param dropOnPlayerKill    drop the hearts as items instead of giving them to the killer
     * @param dropOnNaturalDeath  drop the lost hearts as items on a natural death
     * @param dropIfKillerAtMax   drop the hearts at the killer if they would exceed their cap
     */
    public record DeathRules(
            Health lossOnPlayerKill,
            Health lossOnNaturalDeath,
            boolean loseHeartsToPlayers,
            boolean loseHeartsToNature,
            boolean dropOnPlayerKill,
            boolean dropOnNaturalDeath,
            boolean dropIfKillerAtMax
    ) {}

    /**
     * @param mode         what happens to an eliminated player
     * @param announce     broadcast the elimination (and suppress the vanilla death message)
     * @param rewardKiller whether the lost hearts still go to the killer / get dropped on elimination
     * @param commands     console commands to run; {@code &player&} is replaced with the victim's name
     */
    public record EliminationRules(EliminationMode mode, boolean announce, boolean rewardKiller, List<String> commands) {
        public EliminationRules {
            Objects.requireNonNull(mode, "mode");
            commands = List.copyOf(commands);
        }
    }

    /** @param dropOnCooldown drop the hearts at the killer instead of silently losing them */
    public record HeartGainCooldown(boolean enabled, Duration duration, boolean dropOnCooldown) {
        public HeartGainCooldown {
            Objects.requireNonNull(duration, "duration");
        }
    }

    /**
     * @param commands console commands to run on a detected alt kill; {@code &player&} is replaced
     *                 with each involved player's name, so every command runs once per player
     */
    public record AntiAlt(boolean enabled, boolean preventKill, boolean logAttempt, boolean sendMessage, List<String> commands) {
        public AntiAlt {
            commands = List.copyOf(commands);
        }
    }

    /**
     * Applies to players in a protected state (grace period or bypass permission).
     *
     * @param loseHearts whether a protected victim still loses hearts
     * @param gainHearts whether a protected killer still gains hearts
     */
    public record Protection(boolean loseHearts, boolean gainHearts) {}
}
