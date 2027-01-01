package com.zetaplugins.lifestealz.core.item;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.item.HeartWithdrawal.Verdict;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HeartWithdrawalTest {
    private static Verdict check(int minRemaining, int eliminatedAt, boolean allow, int current, int hearts) {
        return new HeartWithdrawal(minRemaining, Health.ofHearts(eliminatedAt), allow).check(Health.ofHearts(current), hearts);
    }

    @Test
    void needsAtLeastOneHeart() {
        assertThat(check(0, 0, true, 10, 0)).isEqualTo(Verdict.LESS_THAN_ONE);
        assertThat(check(0, 0, true, 10, -5)).isEqualTo(Verdict.LESS_THAN_ONE);
    }

    @Test
    void cannotWithdrawMoreThanThePlayerHas() {
        assertThat(check(0, 0, true, 3, 4)).isEqualTo(Verdict.TOO_FEW_REMAINING);
        assertThat(check(0, 0, true, 3, Integer.MAX_VALUE)).isEqualTo(Verdict.TOO_FEW_REMAINING);
    }

    @Test
    void minimumRemainingIsInclusive() {
        assertThat(check(5, 0, true, 10, 5)).isEqualTo(Verdict.ALLOWED);
        assertThat(check(5, 0, true, 10, 6)).isEqualTo(Verdict.TOO_FEW_REMAINING);
    }

    @Test
    void reachingTheThresholdEliminates() {
        assertThat(check(0, 2, true, 5, 2)).isEqualTo(Verdict.ALLOWED);
        assertThat(check(0, 2, true, 5, 3)).isEqualTo(Verdict.ELIMINATES);
        assertThat(check(0, 0, false, 1, 1)).isEqualTo(Verdict.ELIMINATION_FORBIDDEN);
    }

    @Test
    void halfHeartsStay() {
        assertThat(new HeartWithdrawal(0, Health.ZERO, true).check(Health.ofPoints(3), 1)).isEqualTo(Verdict.ALLOWED);
    }
}
