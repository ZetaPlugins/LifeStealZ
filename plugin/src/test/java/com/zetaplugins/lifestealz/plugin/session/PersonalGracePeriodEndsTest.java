package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PersonalGracePeriodEndsTest {
    private static final Instant JOIN = Instant.parse("2027-01-01T00:00:00Z");

    private final PlayerRecord alice = PlayerRecord.create(UUID.randomUUID(), "alice", Health.ofHearts(10), JOIN);
    private final PlayerRecord bob = PlayerRecord.create(UUID.randomUUID(), "bob", Health.ofHearts(10), JOIN);
    private final PersonalGracePeriodEnds ends = new PersonalGracePeriodEnds();

    @Test
    void reportsEachEndOnce() {
        assertThat(ends.update(List.of(alice, bob), player -> true)).isEmpty();
        assertThat(ends.update(List.of(alice, bob), player -> player.equals(bob))).containsExactly(alice.id());
        assertThat(ends.update(List.of(alice, bob), player -> false)).containsExactly(bob.id());
        assertThat(ends.update(List.of(alice, bob), player -> false)).isEmpty();
    }

    @Test
    void ignoresPlayersWhoWereNotInOne() {
        assertThat(ends.update(List.of(alice), player -> false)).isEmpty();
        assertThat(ends.update(List.of(alice, bob), player -> false)).isEmpty();
    }

    @Test
    void ignoresEndsWhileOffline() {
        ends.update(List.of(alice), player -> true);
        assertThat(ends.update(List.of(), player -> false)).isEmpty();
        assertThat(ends.update(List.of(alice), player -> false)).isEmpty();
    }

    @Test
    void reportsAgainAfterAReset() {
        ends.update(List.of(alice), player -> true);
        ends.update(List.of(alice), player -> false);
        ends.update(List.of(alice), player -> true);
        assertThat(ends.update(List.of(alice), player -> false)).containsExactly(alice.id());
    }
}
