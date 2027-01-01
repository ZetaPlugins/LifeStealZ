package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.player.EliminationTimer;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Instant;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Brings players back whose elimination is over, so that spectators don't have to rejoin and nobody is offered for a
 * revive they don't need. Players who join are checked by {@link SessionListener}.
 */
@Service(eagerlyLoad = true)
public final class EliminationExpiry {
    private static final long FIRST_CHECK_TICKS = 20;
    private static final long CHECK_TICKS = 60 * 20;

    private final JavaPlugin plugin;
    private final StorageService storage;
    private final SettingsService settings;
    private final CommandSupport support;
    private final Logger logger;

    public EliminationExpiry(JavaPlugin plugin, StorageService storage, SettingsService settings,
                             CommandSupport support, Logger logger) {
        this.plugin = plugin;
        this.storage = storage;
        this.settings = settings;
        this.support = support;
        this.logger = logger;
    }

    @PostConstruct
    void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::check, FIRST_CHECK_TICKS, CHECK_TICKS);
    }

    private void check() {
        EliminationTimer timer = settings.get().eliminationTimer();
        if (!timer.isEnabled()) return;
        Instant now = Instant.now();
        storage.players().modifyEliminated(player -> timer.apply(player, now)).whenComplete((changed, error) -> {
            if (error != null) {
                logger.log(Level.SEVERE, "Could not check whose elimination is over", error);
                return;
            }
            // The others only had their time started.
            List<PlayerRecord> back = changed.stream().filter(player -> !player.isEliminated()).toList();
            if (back.isEmpty()) return;
            back.forEach(player -> logger.info("The elimination of " + player.name() + " is over."));
            support.onServerThread(() -> support.syncOnline(back));
        });
    }
}
