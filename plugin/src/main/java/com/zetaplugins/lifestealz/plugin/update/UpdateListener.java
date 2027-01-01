package com.zetaplugins.lifestealz.plugin.update;

import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

/** Tells operators about a new version when they join. */
@EventListener
public final class UpdateListener implements Listener {
    private final Updates updates;
    private final MainConfig config;
    private final Messages messages;

    public UpdateListener(Updates updates, MainConfig config, Messages messages) {
        this.updates = updates;
        this.config = config;
        this.messages = messages;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.isOp() && config.checkForUpdates && updates.isNewVersionAvailable()) {
            messages.send(player, "newVersionAvailable", Map.of());
        }
    }
}
