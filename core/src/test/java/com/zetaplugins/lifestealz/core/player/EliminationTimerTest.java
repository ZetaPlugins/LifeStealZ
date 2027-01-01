package com.zetaplugins.lifestealz.core.player;

import com.zetaplugins.lifestealz.core.Health;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EliminationTimerTest {
    private static final Instant START = Instant.parse("2026-01-01T12:00:00Z");
    private static final Duration DAY = Duration.ofDays(1);
    private static final EliminationTimer TIMER = new EliminationTimer(DAY, Health.ofHearts(2));
    private static final EliminationTimer OFF = new EliminationTimer(Duration.ZERO, Health.ofHearts(2));

    private final PlayerRecord alive = new PlayerRecord(UUID.randomUUID(), "Alice", Health.ofHearts(5), 3, Instant.EPOCH);
    private final PlayerRecord eliminated = alive.eliminated(START);

    @Test
    void bringsThePlayerBackWhenTheTimeIsOver() {
        assertThat(TIMER.apply(eliminated, START.plus(DAY).minusMillis(1))).isSameAs(eliminated);

        PlayerRecord back = TIMER.apply(eliminated, START.plus(DAY));
        assertThat(back.maxHealth()).isEqualTo(Health.ofHearts(2));
        assertThat(back.isEliminationTimeKnown()).isFalse();
    }

    @Test
    void ignoresTheReviveLimitAndDoesNotCountTowardsIt() {
        assertThat(new RevivePolicy(Health.ofHearts(2), 3).canRevive(eliminated)).isFalse();
        assertThat(TIMER.apply(eliminated, START.plus(DAY)).timesRevived()).isEqualTo(3);
    }

    @Test
    void startsTheTimeIfItIsUnknown() {
        PlayerRecord unknown = alive.eliminated(Instant.EPOCH);
        assertThat(TIMER.left(unknown, START)).contains(DAY);
        assertThat(TIMER.apply(unknown, START)).isEqualTo(eliminated);
    }

    @Test
    void leavesOthersAlone() {
        assertThat(TIMER.apply(alive, START)).isSameAs(alive);
        assertThat(TIMER.left(alive, START)).isEmpty();
        assertThat(OFF.apply(eliminated, START.plus(Duration.ofDays(999)))).isSameAs(eliminated);
        assertThat(OFF.left(eliminated, START)).isEmpty();
    }

    @Test
    void tellsTheTimeLeft() {
        assertThat(TIMER.left(eliminated, START.plus(Duration.ofHours(1)))).contains(Duration.ofHours(23));
        assertThat(TIMER.left(eliminated, START.plus(Duration.ofDays(5)))).contains(Duration.ZERO);
    }

    @Test
    void anEarlyReviveClearsTheTime() {
        PlayerRecord revived = RevivePolicy.unlimited(Health.ofHearts(1)).apply(eliminated);
        assertThat(revived.isEliminationTimeKnown()).isFalse();
        assertThat(revived.timesRevived()).isEqualTo(4);
    }
}
