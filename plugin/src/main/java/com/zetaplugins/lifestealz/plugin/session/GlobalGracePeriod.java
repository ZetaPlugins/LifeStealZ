package com.zetaplugins.lifestealz.plugin.session;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;

/**
 * The grace period of the whole server, kept in a file so that it survives restarts.
 *
 * <p>It is changed on the server thread, but may be read from any thread.
 */
final class GlobalGracePeriod {
    /** The end of a grace period that lasts until it is stopped. */
    static final Instant UNTIL_STOPPED = Instant.MAX;
    private static final String KEY = "end";
    private static final String NEVER = "never";

    private final Path file;
    /** Null if there is none. In the past if it has ended, but {@link #clearIfOver} wasn't called yet. */
    private volatile Instant end;

    GlobalGracePeriod(Path file) {
        this.file = file;
    }

    /** @throws IOException if the file is invalid; there is no grace period then */
    void load() throws IOException {
        end = null;
        if (!Files.exists(file)) return;
        String stored = YamlConfiguration.loadConfiguration(file.toFile()).getString(KEY, "");
        try {
            end = stored.equals(NEVER) ? UNTIL_STOPPED : Instant.parse(stored);
        } catch (DateTimeException e) {
            throw new IOException("Invalid end of the global grace period in " + file + ": '" + stored + "'", e);
        }
    }

    /**
     * Replaces the current one, if any.
     * @throws IOException if it could not be saved; it is active nevertheless
     */
    void start(Instant end) throws IOException {
        this.end = end;
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(KEY, end.equals(UNTIL_STOPPED) ? NEVER : end.toString());
        yaml.save(file.toFile());
    }

    /** @throws IOException if the file could not be deleted; the grace period is over nevertheless */
    void stop() throws IOException {
        end = null;
        Files.deleteIfExists(file);
    }

    /** @return whether a grace period has ended since the last call */
    boolean clearIfOver(Instant now) throws IOException {
        if (end == null || now.isBefore(end)) return false;
        stop();
        return true;
    }

    /** @return zero if there is none */
    Duration left(Instant now) {
        Instant end = this.end;
        return end == null || !now.isBefore(end) ? Duration.ZERO : Duration.between(now, end);
    }

    boolean lastsUntilStopped() {
        return UNTIL_STOPPED.equals(end);
    }
}
