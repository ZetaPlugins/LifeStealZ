package com.zetaplugins.lifestealz.core.player;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.HeartAdjustment.Operation;
import com.zetaplugins.lifestealz.core.player.HeartAdjustment.Rejection;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class HeartAdjustmentTest {
    private static final Health TEN = Health.ofHearts(10);
    private static final Optional<Health> CAP = Optional.of(Health.ofHearts(12));

    private static HeartAdjustment adjust(Operation operation, int hearts) {
        return new HeartAdjustment(operation, Health.ofHearts(hearts));
    }

    @Test
    void appliesEachOperation() {
        assertThat(adjust(Operation.ADD, 3).applyTo(TEN)).isEqualTo(Health.ofHearts(13));
        assertThat(adjust(Operation.SET, 3).applyTo(TEN)).isEqualTo(Health.ofHearts(3));
        assertThat(adjust(Operation.REMOVE, 3).applyTo(TEN)).isEqualTo(Health.ofHearts(7));
    }

    @Test
    void neverLeavesAPlayerWithoutHearts() {
        assertThat(adjust(Operation.SET, 0).check(TEN, CAP)).contains(Rejection.NO_HEARTS_LEFT);
        assertThat(adjust(Operation.REMOVE, 10).check(TEN, CAP)).contains(Rejection.NO_HEARTS_LEFT);
        assertThat(adjust(Operation.REMOVE, 11).check(TEN, CAP)).contains(Rejection.NO_HEARTS_LEFT);
        assertThat(adjust(Operation.REMOVE, 9).check(TEN, CAP)).isEmpty();
    }

    @Test
    void capIsInclusiveAndOptional() {
        assertThat(adjust(Operation.ADD, 2).check(TEN, CAP)).isEmpty();
        assertThat(adjust(Operation.ADD, 3).check(TEN, CAP)).contains(Rejection.ABOVE_CAP);
        assertThat(adjust(Operation.SET, 13).check(TEN, CAP)).contains(Rejection.ABOVE_CAP);
        assertThat(adjust(Operation.SET, 13).check(TEN, Optional.empty())).isEmpty();
    }

    @Test
    void capDoesNotPreventRemoving() {
        assertThat(adjust(Operation.REMOVE, 1).check(Health.ofHearts(30), CAP)).isEmpty();
    }
}
