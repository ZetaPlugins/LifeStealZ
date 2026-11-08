package com.zetaplugins.lifestealz.core.death;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.death.DeathEffect.*;
import com.zetaplugins.lifestealz.core.death.DeathOutcome.Kind;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;

import static com.zetaplugins.lifestealz.core.death.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class DeathResolverTest {

    private final DeathResolver resolver = new DeathResolver();
    private final Participant alice = player("alice").hearts(10).build();
    private final Participant bob = player("bob").hearts(10).build();

    private DeathOutcome pvp(Fixtures.SettingsBuilder settings, Participant victim, Participant killer) {
        return resolver.resolve(DeathContext.pvp(victim, killer, NOW), settings.build());
    }

    private DeathOutcome natural(Fixtures.SettingsBuilder settings, Participant victim) {
        return resolver.resolve(DeathContext.natural(victim, NOW), settings.build());
    }

    @Nested
    class PvP {
        @Test
        void killerTakesVictimsHeart() {
            DeathOutcome outcome = pvp(settings(), alice, bob);

            assertThat(outcome.kind()).isEqualTo(Kind.PVP_DEATH);
            assertThat(outcome.effects(SetMaxHealth.class)).containsExactlyInAnyOrder(
                    new SetMaxHealth(alice.id(), Health.ofHearts(9)),
                    new SetMaxHealth(bob.id(), Health.ofHearts(11)));
            assertThat(outcome.effects(Heal.class)).containsExactly(new Heal(bob.id(), Health.ofHearts(1)));
            assertThat(outcome.effects(RecordHeartGain.class)).containsExactly(new RecordHeartGain(bob.id(), NOW));
            assertThat(outcome.has(DropHearts.class)).isFalse();
        }

        @Test
        void dropOnPlayerKillDropsAtVictimInsteadOfGiving() {
            var s = settings();
            s.dropOnPlayerKill = true;

            DeathOutcome outcome = pvp(s, alice, bob);

            assertThat(outcome.effects(SetMaxHealth.class)).containsExactly(new SetMaxHealth(alice.id(), Health.ofHearts(9)));
            assertThat(outcome.effects(DropHearts.class))
                    .containsExactly(new DropHearts(DropSite.VICTIM, HeartItemKind.KILL, 1));
        }

        @Test
        void killerAtCapGetsHeartsDroppedAtThem() {
            Participant cappedBob = player("bob").hearts(20).cap(20).build();

            DeathOutcome outcome = pvp(settings(), alice, cappedBob);

            assertThat(outcome.effects(SetMaxHealth.class)).containsExactly(new SetMaxHealth(alice.id(), Health.ofHearts(9)));
            assertThat(outcome.effects(DropHearts.class))
                    .containsExactly(new DropHearts(DropSite.KILLER, HeartItemKind.MAX_HEARTS, 1));
        }

        @Test
        void killerAtCapWithoutDropIsToldAndHeartIsLost() {
            var s = settings();
            s.dropIfKillerAtMax = false;
            Participant cappedBob = player("bob").hearts(20).cap(20).build();

            DeathOutcome outcome = pvp(s, alice, cappedBob);

            assertThat(outcome.has(DropHearts.class)).isFalse();
            assertThat(outcome.effects(Message.class)).extracting(Message::key)
                    .containsExactly(MessageKeys.MAX_HEART_LIMIT_REACHED);
        }

        @Test
        void permissionCapAboveConfigMaxAllowsGain() {
            Participant bigBob = player("bob").hearts(20).cap(30).build();

            DeathOutcome outcome = pvp(settings(), alice, bigBob);

            assertThat(outcome.effects(SetMaxHealth.class)).contains(new SetMaxHealth(bigBob.id(), Health.ofHearts(21)));
        }

        @Test
        void killerOnCooldownDropsHeartAtKiller() {
            var s = settings();
            s.cooldownEnabled = true;
            Participant recentBob = player("bob").gainedHeartsAgo(Duration.ofSeconds(30)).build();

            DeathOutcome outcome = pvp(s, alice, recentBob);

            assertThat(outcome.effects(DropHearts.class))
                    .containsExactly(new DropHearts(DropSite.KILLER, HeartItemKind.HEART_GAIN_COOLDOWN, 1));
            assertThat(outcome.effects(Message.class)).singleElement().satisfies(m -> {
                assertThat(m.key()).isEqualTo(MessageKeys.HEART_GAIN_COOLDOWN);
                assertThat(m.placeholders()).containsEntry("%time%", Duration.ofSeconds(90));
            });
        }

        @Test
        void expiredCooldownAllowsGain() {
            var s = settings();
            s.cooldownEnabled = true;
            Participant oldBob = player("bob").gainedHeartsAgo(Duration.ofMinutes(5)).build();

            assertThat(pvp(s, alice, oldBob).has(RecordHeartGain.class)).isTrue();
        }

        @Test
        void cooldownAndCapNeverDropTwice() {
            var s = settings();
            s.cooldownEnabled = true;
            Participant bob = player("bob").hearts(20).cap(20).gainedHeartsAgo(Duration.ofSeconds(1)).build();

            assertThat(pvp(s, alice, bob).effects(DropHearts.class)).hasSize(1);
        }

        @Test
        void killingYourselfIsANaturalDeath() {
            DeathOutcome outcome = pvp(settings(), alice, alice);

            assertThat(outcome.kind()).isEqualTo(Kind.NATURAL_DEATH);
        }

        @Test
        void pvpLossDisabled() {
            var s = settings();
            s.loseHeartsToPlayers = false;

            assertThat(pvp(s, alice, bob)).isEqualTo(new DeathOutcome(Kind.NO_HEART_LOSS, List.of()));
        }

        /** v2 bug: {@code heartsPerKill: 0} turned on natural heart loss even when it was disabled. */
        @Test
        void zeroHeartsPerKillDoesNotAffectNaturalDeaths() {
            var s = settings();
            s.heartsPerKill = 0;
            s.loseHeartsToNature = false;

            assertThat(natural(s, alice).kind()).isEqualTo(Kind.NO_HEART_LOSS);
            assertThat(pvp(s, alice, bob).kind()).isEqualTo(Kind.NO_HEART_LOSS);
        }
    }

    @Nested
    class Natural {
        @Test
        void losesAndDropsHeart() {
            DeathOutcome outcome = natural(settings(), alice);

            assertThat(outcome.kind()).isEqualTo(Kind.NATURAL_DEATH);
            assertThat(outcome.effects(SetMaxHealth.class)).containsExactly(new SetMaxHealth(alice.id(), Health.ofHearts(9)));
            assertThat(outcome.effects(DropHearts.class))
                    .containsExactly(new DropHearts(DropSite.VICTIM, HeartItemKind.NATURAL_DEATH, 1));
        }

        @Test
        void regionWithoutHeartLoss() {
            DeathContext ctx = new DeathContext(alice, null, NOW, false, false);

            assertThat(resolver.resolve(ctx, settings().build()).effects()).isEmpty();
        }
    }

    @Nested
    class Protection {
        @Test
        void victimBypassBlocksEverything() {
            Participant protectedAlice = player("alice").withBypass().build();

            DeathOutcome outcome = pvp(settings(), protectedAlice, bob);

            assertThat(outcome.kind()).isEqualTo(Kind.BYPASS);
            assertThat(outcome.effects()).containsExactly(new Message(protectedAlice.id(), MessageKeys.BYPASS_VICTIM, java.util.Map.of()));
        }

        @Test
        void killerBypassAlsoProtectsVictim() {
            Participant protectedBob = player("bob").withBypass().build();

            DeathOutcome outcome = pvp(settings(), alice, protectedBob);

            assertThat(outcome.kind()).isEqualTo(Kind.BYPASS);
            assertThat(outcome.has(SetMaxHealth.class)).isFalse();
        }

        @Test
        void victimInGraceKeepsHearts() {
            Participant newAlice = player("alice").inGracePeriod().build();

            DeathOutcome outcome = pvp(settings(), newAlice, bob);

            assertThat(outcome.kind()).isEqualTo(Kind.GRACE_PERIOD);
            assertThat(outcome.has(SetMaxHealth.class)).isFalse();
        }

        /** v2 bug: a killer in their grace period was told they gained nothing, then gained the heart anyway. */
        @Test
        void killerInGraceDoesNotGain() {
            Participant newBob = player("bob").inGracePeriod().build();

            DeathOutcome outcome = pvp(settings(), alice, newBob);

            assertThat(outcome.effects(SetMaxHealth.class)).containsExactly(new SetMaxHealth(alice.id(), Health.ofHearts(9)));
            assertThat(outcome.effects(Message.class)).extracting(Message::key)
                    .containsExactly(MessageKeys.NO_HEART_GAIN_IN_GRACE_PERIOD);
        }
    }

    @Nested
    class AntiAlt {
        private DeathOutcome altKill(Fixtures.SettingsBuilder s) {
            return resolver.resolve(new DeathContext(alice, bob, NOW, true, true), s.build());
        }

        @Test
        void loggedButAllowedByDefault() {
            DeathOutcome outcome = altKill(settings());

            assertThat(outcome.kind()).isEqualTo(Kind.PVP_DEATH);
            assertThat(outcome.effects(LogAltKill.class)).containsExactly(new LogAltKill("bob", "alice"));
        }

        @Test
        void preventedKillChangesNoHearts() {
            var s = settings();
            s.antiAltPreventKill = true;
            s.antiAltCommands.add("ban &player& 1h");

            DeathOutcome outcome = altKill(s);

            assertThat(outcome.kind()).isEqualTo(Kind.ALT_KILL_PREVENTED);
            assertThat(outcome.has(SetMaxHealth.class)).isFalse();
            assertThat(outcome.effects(RunConsoleCommands.class)).singleElement()
                    .extracting(RunConsoleCommands::commands)
                    .isEqualTo(List.of("ban bob 1h", "ban alice 1h"));
        }
    }

    @Nested
    class Elimination {
        private final Participant lastHeartAlice = player("alice").hearts(1).build();

        @Test
        void banModeEliminatesAnnouncesAndRewardsKiller() {
            var s = settings();
            s.eliminationCommands.add("say &player& is out");

            DeathOutcome outcome = pvp(s, lastHeartAlice, bob);

            assertThat(outcome.kind()).isEqualTo(Kind.ELIMINATION);
            assertThat(outcome.effects(Eliminate.class)).containsExactly(new Eliminate(lastHeartAlice.id(), EliminationMode.BAN));
            assertThat(outcome.effects(SetMaxHealth.class)).containsExactly(new SetMaxHealth(bob.id(), Health.ofHearts(11)));
            assertThat(outcome.effects(Broadcast.class)).extracting(Broadcast::key).containsExactly(MessageKeys.ELIMINATED_BY_PLAYER);
            assertThat(outcome.has(SuppressDeathMessage.class)).isTrue();
            assertThat(outcome.effects(EliminationWebhook.class)).containsExactly(new EliminationWebhook("alice", "bob"));
            assertThat(outcome.effects(RunConsoleCommands.class)).singleElement()
                    .extracting(RunConsoleCommands::commands).isEqualTo(List.of("say alice is out"));
        }

        @Test
        void spectatorMode() {
            var s = settings();
            s.eliminationMode = EliminationMode.SPECTATOR;

            DeathOutcome outcome = natural(s, lastHeartAlice);

            assertThat(outcome.effects(Eliminate.class)).containsExactly(new Eliminate(lastHeartAlice.id(), EliminationMode.SPECTATOR));
            assertThat(outcome.effects(Broadcast.class)).extracting(Broadcast::key).containsExactly(MessageKeys.ELIMINATED_BY_NATURE);
        }

        @Test
        void respawnModeResetsToReviveHearts() {
            var s = settings();
            s.eliminationMode = EliminationMode.RESPAWN;
            s.reviveHearts = 3;

            DeathOutcome outcome = pvp(s, lastHeartAlice, bob);

            assertThat(outcome.kind()).isEqualTo(Kind.ELIMINATION);
            assertThat(outcome.has(Eliminate.class)).isFalse();
            assertThat(outcome.has(Broadcast.class)).isFalse();
            assertThat(outcome.effects(SetMaxHealth.class)).contains(new SetMaxHealth(lastHeartAlice.id(), Health.ofHearts(3)));
        }

        @Test
        void noRewardOnEliminationWhenDisabled() {
            var s = settings();
            s.rewardKillerOnElimination = false;

            DeathOutcome outcome = pvp(s, lastHeartAlice, bob);

            assertThat(outcome.has(SetMaxHealth.class)).isFalse();
            assertThat(outcome.has(DropHearts.class)).isFalse();
        }

        @Test
        void reachingMinHeartsEliminates() {
            var s = settings();
            s.minHearts = 3;

            assertThat(natural(s, player("alice").hearts(4).build()).kind()).isEqualTo(Kind.ELIMINATION);
            assertThat(natural(s, player("alice").hearts(5).build()).kind()).isEqualTo(Kind.NATURAL_DEATH);
        }

        @ParameterizedTest
        @EnumSource(value = EliminationMode.class, names = {"BAN", "SPECTATOR"})
        void silentEliminationWhenNotAnnounced(EliminationMode mode) {
            var s = settings();
            s.eliminationMode = mode;
            s.announceElimination = false;

            DeathOutcome outcome = natural(s, lastHeartAlice);

            assertThat(outcome.has(Broadcast.class)).isFalse();
            assertThat(outcome.has(SuppressDeathMessage.class)).isFalse();
            assertThat(outcome.has(EliminationWebhook.class)).isTrue();
        }
    }
}
