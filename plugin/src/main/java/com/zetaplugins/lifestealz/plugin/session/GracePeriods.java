package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A player is in a grace period during their personal one, which starts when they first join, and during the global
 * one, which admins start and stop for everyone. Both have the same effects and don't influence each other.
 */
@Service(eagerlyLoad = true) // to announce the end of a global one from before a restart
public final class GracePeriods {
    private static final String FILE = "globalGracePeriod.yml";
    private static final long CHECK_TICKS = 20;

    private final JavaPlugin plugin;
    private final StorageService storage;
    private final SettingsService settings;
    private final Messages messages;
    private final Logger logger;
    private final GlobalGracePeriod global;
    private final PersonalGracePeriodEnds personalEnds = new PersonalGracePeriodEnds();

    public GracePeriods(JavaPlugin plugin, StorageService storage, SettingsService settings, Messages messages,
                        Logger logger) {
        this.plugin = plugin;
        this.storage = storage;
        this.settings = settings;
        this.messages = messages;
        this.logger = logger;
        this.global = new GlobalGracePeriod(plugin.getDataFolder().toPath().resolve(FILE));
    }

    @PostConstruct
    void load() {
        try {
            global.load();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not load the global grace period", e);
        }
        Bukkit.getScheduler().runTaskTimer(plugin, this::announceEnds, CHECK_TICKS, CHECK_TICKS);
    }

    private void announceEnds() {
        boolean globalOver = announceGlobalEnd();
        Instant now = Instant.now();
        PluginSettings current = settings.get();
        List<PlayerRecord> online = Bukkit.getOnlinePlayers().stream()
                .map(player -> storage.players().session(player.getUniqueId()))
                .flatMap(Optional::stream)
                .toList();
        List<UUID> ended = personalEnds.update(online, record -> !personalLeft(record, now, current).isZero());
        // They are still protected by the global one, or were just told that it ended.
        if (globalOver || !global.left(now).isZero()) return;
        for (UUID id : ended) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) messages.send(player, "gracePeriodEnd", Map.of());
        }
    }

    /** @return whether it has just ended */
    private boolean announceGlobalEnd() {
        boolean over;
        try {
            over = global.clearIfOver(Instant.now());
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not delete the file of the global grace period", e);
            over = true;
        }
        if (over) messages.broadcast("globalGracePeriodEnd", Map.of());
        return over;
    }

    /** Starts the global grace period for the given time, replacing the current one. Server thread only. */
    public void startGlobal(Duration duration) {
        start(Instant.now().plus(duration));
        messages.broadcast("globalGracePeriodStart", Map.of("%time%", duration));
    }

    /** Like {@link #startGlobal}, but it lasts until {@link #stopGlobal}. */
    public void startGlobalUntilStopped() {
        start(GlobalGracePeriod.UNTIL_STOPPED);
        messages.broadcast("globalGracePeriodStartUnlimited", Map.of());
    }

    private void start(Instant end) {
        try {
            global.start(end);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save the global grace period. It won't survive a restart.", e);
        }
    }

    /**
     * Server thread only.
     * @return false if there is no global grace period
     */
    public boolean stopGlobal() {
        if (globalLeft(Instant.now()).isZero()) return false;
        try {
            global.stop();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not delete the file of the global grace period. It may be back after a restart.", e);
        }
        messages.broadcast("globalGracePeriodEnd", Map.of());
        return true;
    }

    /** @return zero if there is none; meaningless if it {@link #globalLastsUntilStopped} */
    public Duration globalLeft(Instant now) {
        return global.left(now);
    }

    public boolean globalLastsUntilStopped() {
        return global.lastsUntilStopped();
    }

    /** Whether the player is in their personal or the global grace period. */
    public boolean isActive(PlayerRecord record, Instant now) {
        return !left(record, now).isZero();
    }

    /** @return time until neither grace period protects the player; meaningless if {@link #globalLastsUntilStopped} */
    public Duration left(PlayerRecord record, Instant now) {
        Duration personal = personalLeft(record, now, settings.get());
        Duration everyone = global.left(now);
        return personal.compareTo(everyone) > 0 ? personal : everyone;
    }

    /** @return zero if the player is not in their personal grace period */
    public static Duration personalLeft(PlayerRecord record, Instant now, PluginSettings s) {
        if (!s.gracePeriodEnabled() || record.firstJoin().equals(Instant.EPOCH)) return Duration.ZERO;
        Duration left = Duration.between(now, record.firstJoin().plus(s.gracePeriodDuration()));
        return left.isNegative() ? Duration.ZERO : left;
    }
}
