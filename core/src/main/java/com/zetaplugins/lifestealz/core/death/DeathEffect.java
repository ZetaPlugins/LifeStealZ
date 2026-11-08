package com.zetaplugins.lifestealz.core.death;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * One thing that should happen as a result of a death. The rules only describe effects and the Paper
 * layer's executor applies them.
 */
public sealed interface DeathEffect {

    /** Set a player's max health to an absolute value. */
    record SetMaxHealth(UUID player, Health value) implements DeathEffect {}

    /** Heal a player by up to {@code amount}, never above their (new) max health. */
    record Heal(UUID player, Health amount) implements DeathEffect {}

    /** Remember that the player gained hearts now, for the heart gain cooldown. */
    record RecordHeartGain(UUID player, Instant at) implements DeathEffect {}

    /** Drop heart items in the world. */
    record DropHearts(DropSite site, HeartItemKind kind, int amount) implements DeathEffect {
        public DropHearts {
            if (amount <= 0) throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }

    /** Eliminate the player; only {@link EliminationMode#BAN} or {@link EliminationMode#SPECTATOR}. */
    record Eliminate(UUID player, EliminationMode mode) implements DeathEffect {
        public Eliminate {
            if (mode == EliminationMode.RESPAWN) {
                throw new IllegalArgumentException("RESPAWN is not an elimination; use SetMaxHealth");
            }
        }
    }

    /**
     * Send a localized message to one player.
     *
     * @param placeholders placeholder to value; values are Strings, numbers or {@link java.time.Duration}s,
     *                     which the executor formats for display
     */
    record Message(UUID recipient, String key, Map<String, Object> placeholders) implements DeathEffect {
        public Message {
            placeholders = Map.copyOf(placeholders);
        }
    }

    /** Broadcast a localized message to the whole server. */
    record Broadcast(String key, Map<String, Object> placeholders) implements DeathEffect {
        public Broadcast {
            placeholders = Map.copyOf(placeholders);
        }
    }

    /** Remove the vanilla death message (because an elimination announcement replaces it). */
    record SuppressDeathMessage() implements DeathEffect {}

    /** Run commands as the console. Placeholders are already substituted. */
    record RunConsoleCommands(List<String> commands) implements DeathEffect {
        public RunConsoleCommands {
            commands = List.copyOf(commands);
        }
    }

    /** Write a warning to the server log about a suspected alt account kill. */
    record LogAltKill(String killerName, String victimName) implements DeathEffect {}

    /** Notify the configured Discord webhook about an elimination. */
    record EliminationWebhook(String victimName, String killerName) implements DeathEffect {
        public EliminationWebhook {
            Objects.requireNonNull(victimName, "victimName");
        }
    }

    /** Where dropped hearts appear. */
    enum DropSite {
        VICTIM,
        KILLER
    }

    /** Which configured heart item to drop (see {@code heartItem} in config.yml). */
    enum HeartItemKind {
        /** Dropped from a player kill. */
        KILL,
        /** Dropped from a natural death. */
        NATURAL_DEATH,
        /** Dropped because the killer is on heart gain cooldown. */
        HEART_GAIN_COOLDOWN,
        /** Dropped because the killer is already at their heart cap. */
        MAX_HEARTS
    }
}
