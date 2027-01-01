package com.zetaplugins.lifestealz.core.death;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings.*;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class Fixtures {
    private Fixtures() {}

    static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    static SettingsBuilder settings() {
        return new SettingsBuilder();
    }

    static PlayerBuilder player(String name) {
        return new PlayerBuilder(name);
    }

    static final class SettingsBuilder {
        int startHearts = 10, maxHearts = 20, reviveHearts = 1, minHearts = 0;
        int heartsPerKill = 1, heartsPerNaturalDeath = 1;
        boolean loseHeartsToPlayers = true, loseHeartsToNature = true;
        boolean dropOnPlayerKill = false, dropOnNaturalDeath = true, dropIfKillerAtMax = true;
        EliminationMode eliminationMode = EliminationMode.BAN;
        boolean announceElimination = true, rewardKillerOnElimination = true;
        List<String> eliminationCommands = new ArrayList<>();
        boolean cooldownEnabled = false, dropOnCooldown = true;
        Duration cooldown = Duration.ofMinutes(2);
        boolean antiAltEnabled = true, antiAltPreventKill = false, antiAltLog = true, antiAltMessage = false;
        List<String> antiAltCommands = new ArrayList<>();
        boolean graceLoseHearts = false, graceGainHearts = false;
        boolean bypassLoseHearts = false, bypassGainHearts = false;

        LifestealSettings build() {
            return new LifestealSettings(
                    new HeartLimits(Health.ofHearts(startHearts), Health.ofHearts(maxHearts),
                            Health.ofHearts(reviveHearts), Health.ofHearts(minHearts)),
                    new DeathRules(Health.ofHearts(heartsPerKill), Health.ofHearts(heartsPerNaturalDeath),
                            loseHeartsToPlayers, loseHeartsToNature, dropOnPlayerKill, dropOnNaturalDeath, dropIfKillerAtMax),
                    new EliminationRules(eliminationMode, announceElimination, rewardKillerOnElimination, eliminationCommands),
                    new HeartGainCooldown(cooldownEnabled, cooldown, dropOnCooldown),
                    new AntiAlt(antiAltEnabled, antiAltPreventKill, antiAltLog, antiAltMessage, antiAltCommands),
                    new Protection(graceLoseHearts, graceGainHearts),
                    new Protection(bypassLoseHearts, bypassGainHearts)
            );
        }
    }

    static final class PlayerBuilder {
        final UUID id;
        final String name;
        Health maxHealth = Health.ofHearts(10);
        Health cap = Health.ofHearts(20);
        boolean grace, bypass;
        Instant lastHeartGain;

        PlayerBuilder(String name) {
            this.name = name;
            this.id = UUID.nameUUIDFromBytes(name.getBytes());
        }

        PlayerBuilder hearts(int hearts) { maxHealth = Health.ofHearts(hearts); return this; }
        PlayerBuilder cap(int hearts) { cap = Health.ofHearts(hearts); return this; }
        PlayerBuilder inGracePeriod() { grace = true; return this; }
        PlayerBuilder withBypass() { bypass = true; return this; }
        PlayerBuilder gainedHeartsAgo(Duration ago) { lastHeartGain = NOW.minus(ago); return this; }

        Participant build() {
            return new Participant(id, name, maxHealth, cap, grace, bypass, lastHeartGain);
        }
    }
}
