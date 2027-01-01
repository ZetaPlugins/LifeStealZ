package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.di.annotation.Service;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Instant;
import java.util.Map;

@Service
public final class EliminationEnforcer {
    private final JavaPlugin plugin;
    private final SettingsService settings;
    private final Messages messages;
    private final NamespacedKey spectatorMarker;

    public EliminationEnforcer(JavaPlugin plugin, SettingsService settings, Messages messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.spectatorMarker = new NamespacedKey(plugin, "eliminated_spectator");
    }

    public void sync(Player player, PlayerRecord record) {
        if (!record.isEliminated()) {
            PlayerHealth.setMax(player, record.maxHealth());
            releaseFromSpectator(player);
            return;
        }
        EliminationMode mode = settings.get().rules().elimination().mode();
        switch (mode) {
            case BAN -> kick(player, record);
            case SPECTATOR -> lockInSpectator(player);
            case RESPAWN -> { } // RESPAWN never eliminates; an eliminated record here stems from another mode
        }
    }

    /** Kicks next tick, so it never happens in the middle of another event. */
    public void kick(Player player, PlayerRecord record) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.kick(banMessage(record));
        });
    }

    /** What an eliminated player sees when they are kicked or can't join. */
    Component banMessage(PlayerRecord record) {
        return settings.get().eliminationTimer().left(record, Instant.now())
                .map(left -> messages.component("eliminatedJoinTemporary", Map.of("%time%", left)))
                .orElseGet(() -> messages.component("eliminatedJoin", Map.of()));
    }

    private void lockInSpectator(Player player) {
        if (player.isDead()) return; // applied again after respawn
        player.getPersistentDataContainer().set(spectatorMarker, PersistentDataType.BOOLEAN, true);
        player.setGameMode(GameMode.SPECTATOR);
    }

    /** Brings back players we put into spectator mode, e.g. after a revive while they were offline. */
    private void releaseFromSpectator(Player player) {
        if (!player.getPersistentDataContainer().has(spectatorMarker)) return;
        player.getPersistentDataContainer().remove(spectatorMarker);
        player.setGameMode(Bukkit.getDefaultGameMode());
        Location respawn = player.getRespawnLocation();
        player.teleport(respawn != null ? respawn : player.getWorld().getSpawnLocation());
    }
}
