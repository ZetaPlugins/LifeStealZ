package com.zetaplugins.lifestealz.core.item;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.item.HeartUse.Rejection;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class HeartUseTest {
    private static final Health CAP = Health.ofHearts(20);

    private static HeartUse use(int value, int min, Integer max) {
        return new HeartUse(Health.ofHearts(value), Health.ofHearts(min), Optional.ofNullable(max).map(Health::ofHearts));
    }

    @Test
    void mayReachButNotExceedTheCap() {
        assertThat(use(2, 0, null).check(Health.ofHearts(18), CAP)).isEmpty();
        assertThat(use(2, 0, null).check(Health.ofHearts(19), CAP)).contains(Rejection.ABOVE_CAP);
    }

    @Test
    void itemMinimumIsInclusive() {
        assertThat(use(1, 5, null).check(Health.ofHearts(5), CAP)).isEmpty();
        assertThat(use(1, 5, null).check(Health.ofHearts(4), CAP)).contains(Rejection.BELOW_ITEM_MINIMUM);
    }

    @Test
    void itemMaximumIsExclusive() {
        assertThat(use(1, 0, 10).check(Health.ofHearts(9), CAP)).isEmpty();
        assertThat(use(1, 0, 10).check(Health.ofHearts(10), CAP)).contains(Rejection.ITEM_MAXIMUM_REACHED);
    }
}
