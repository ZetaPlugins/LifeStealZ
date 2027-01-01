package com.zetaplugins.lifestealz.plugin.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GlobalGracePeriodTest {
    private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");

    @TempDir
    Path folder;
    private Path file;
    private GlobalGracePeriod period;

    @BeforeEach
    void setUp() {
        file = folder.resolve("globalGracePeriod.yml");
        period = new GlobalGracePeriod(file);
    }

    private GlobalGracePeriod afterRestart() throws IOException {
        GlobalGracePeriod loaded = new GlobalGracePeriod(file);
        loaded.load();
        return loaded;
    }

    @Test
    void noneByDefault() throws IOException {
        assertThat(afterRestart().left(NOW)).isZero();
        assertThat(period.clearIfOver(NOW)).isFalse();
    }

    @Test
    void endsOnceAfterTheGivenTime() throws IOException {
        period.start(NOW.plusSeconds(60));
        assertThat(period.left(NOW)).isEqualTo(Duration.ofSeconds(60));
        assertThat(period.clearIfOver(NOW.plusSeconds(59))).isFalse();
        assertThat(period.left(NOW.plusSeconds(60))).isZero();
        assertThat(period.clearIfOver(NOW.plusSeconds(60))).isTrue();
        assertThat(period.clearIfOver(NOW.plusSeconds(61))).isFalse();
        assertThat(file).doesNotExist();
    }

    @Test
    void survivesARestart() throws IOException {
        period.start(NOW.plusSeconds(60));
        assertThat(afterRestart().left(NOW.plusSeconds(10))).isEqualTo(Duration.ofSeconds(50));
        assertThat(afterRestart().lastsUntilStopped()).isFalse();
    }

    @Test
    void canLastUntilStopped() throws IOException {
        period.start(GlobalGracePeriod.UNTIL_STOPPED);
        GlobalGracePeriod loaded = afterRestart();
        assertThat(loaded.lastsUntilStopped()).isTrue();
        assertThat(loaded.left(NOW)).isPositive();
        assertThat(loaded.clearIfOver(NOW.plus(Duration.ofDays(10_000)))).isFalse();
        loaded.stop();
        assertThat(loaded.left(NOW)).isZero();
        assertThat(loaded.lastsUntilStopped()).isFalse();
        assertThat(afterRestart().left(NOW)).isZero();
    }

    @Test
    void invalidFileMeansNone() throws IOException {
        Files.writeString(file, "end: tomorrow");
        assertThatThrownBy(period::load).isInstanceOf(IOException.class).hasMessageContaining("tomorrow");
        assertThat(period.left(NOW)).isZero();
    }
}
