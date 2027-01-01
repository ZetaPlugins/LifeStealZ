package com.zetaplugins.lifestealz.plugin.pack;

import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

@EventListener
public final class PackListener implements Listener {
    private final ResourcePacks packs;

    public PackListener(ResourcePacks packs) {
        this.packs = packs;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        packs.send(event.getPlayer());
    }
}
