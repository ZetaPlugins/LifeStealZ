package com.zetaplugins.lifestealz.plugin.update;

import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.integration.updatechecker.ModrinthUpdateChecker;
import org.bukkit.plugin.java.JavaPlugin;

/** Looks for a newer version on Modrinth. ZetaCore runs the check once on startup, off the server thread. */
@Service
public final class Updates extends ModrinthUpdateChecker {
    private final MainConfig config;

    public Updates(JavaPlugin plugin, MainConfig config) {
        super(plugin, "lifestealz");
        this.config = config;
    }

    @Override
    public void checkForUpdates(boolean logMessage) {
        if (config.checkForUpdates) super.checkForUpdates(logMessage);
    }
}
