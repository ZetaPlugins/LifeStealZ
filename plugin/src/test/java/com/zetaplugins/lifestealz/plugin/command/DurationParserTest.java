package com.zetaplugins.lifestealz.plugin.command;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class DurationParserTest {
    @Test
    void readsUnitsAndPlainSeconds() {
        assertThat(DurationParser.parse("300")).contains(Duration.ofMinutes(5));
        assertThat(DurationParser.parse("45s")).contains(Duration.ofSeconds(45));
        assertThat(DurationParser.parse("90m")).contains(Duration.ofMinutes(90));
        assertThat(DurationParser.parse("1D12h")).contains(Duration.ofHours(36));
        assertThat(DurationParser.parse("1d2h3m4s")).contains(Duration.ofSeconds(93784));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "0m", "-5", "1.5h", "m", "1m1h", "1w", "99999999999999999999"})
    void rejectsEverythingElse(String text) {
        assertThat(DurationParser.parse(text)).isEmpty();
    }
}
