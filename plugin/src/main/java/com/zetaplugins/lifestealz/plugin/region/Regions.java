package com.zetaplugins.lifestealz.plugin.region;

import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.logging.Level;
import java.util.logging.Logger;

/** What the region a player is in allows. Without WorldGuard, everything is allowed. */
@Service
public final class Regions {
    private static final String WORLD_GUARD = "WorldGuard";

    /** Call this while the plugin is loading: WorldGuard doesn't accept new flags once it is enabled. */
    public static void registerFlags(Logger logger) {
        if (Bukkit.getPluginManager().getPlugin(WORLD_GUARD) == null) return;
        try {
            HeartLossFlag.register();
        } catch (RuntimeException | LinkageError e) {
            logger.log(Level.WARNING, "Could not register the WorldGuard flags, so they won't have any effect", e);
        }
    }

    public boolean allowsHeartLoss(Player player) {
        return !Bukkit.getPluginManager().isPluginEnabled(WORLD_GUARD) || HeartLossFlag.allows(player);
    }
}
