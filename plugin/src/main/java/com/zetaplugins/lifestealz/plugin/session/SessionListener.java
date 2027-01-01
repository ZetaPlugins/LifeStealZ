package com.zetaplugins.lifestealz.plugin.session;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

@EventListener
public final class SessionListener implements Listener {
    private static final long LOAD_TIMEOUT_SECONDS = 10;
    private static final Component LOAD_FAILED = Component.text(
            "LifeStealZ could not load your player data. Please try again in a moment.", NamedTextColor.RED);

    private final StorageService storage;
    private final SettingsService settings;
    private final EliminationEnforcer enforcer;
    private final Logger logger;

    public SessionListener(StorageService storage,
                           SettingsService settings,
                           EliminationEnforcer enforcer,
                           Logger logger) {
        this.storage = storage;
        this.settings = settings;
        this.enforcer = enforcer;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        UUID id = event.getUniqueId();
        String name = event.getName();

        PlayerRecord record;
        try {
            record = storage.players()
                    .openSession(id, name, () -> PlayerRecord.create(id, name, settings.get().rules().hearts().start(), Instant.now()))
                    .get(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (record.isEliminated()) {
                // Don't make them wait for the next check of EliminationExpiry.
                record = storage.players().update(id, r -> settings.get().eliminationTimer().apply(r, Instant.now()))
                        .orElse(record);
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Could not load player data for " + name + " (" + id + ")", e);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, LOAD_FAILED);
            return;
        }

        if (record.isEliminated() && settings.get().rules().elimination().mode() == EliminationMode.BAN) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, enforcer.banMessage(record));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLoginResult(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            storage.players().closeSession(event.getUniqueId());
        }
    }

    @SuppressWarnings("deprecation") // Still fired by Paper; catches whitelist / full server denials.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            storage.players().closeSession(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        storage.players().session(player.getUniqueId()).ifPresentOrElse(
                record -> enforcer.sync(player, record),
                () -> {
                    logger.severe("No player data loaded for " + player.getName() + "; kicking to be safe.");
                    player.kick(LOAD_FAILED);
                });
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        Player player = event.getPlayer();
        storage.players().session(player.getUniqueId()).ifPresent(record -> enforcer.sync(player, record));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        storage.players().closeSession(event.getPlayer().getUniqueId());
    }
}
