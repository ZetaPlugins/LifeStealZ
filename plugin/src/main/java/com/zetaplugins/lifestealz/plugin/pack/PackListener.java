package com.zetaplugins.lifestealz.plugin.pack;

import com.zetaplugins.lifestealz.plugin.item.revive.ReviveBeacons;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

@EventListener
public final class PackListener implements Listener {
    private final ResourcePacks packs;
    private final ReviveBeacons beacons;

    public PackListener(ResourcePacks packs, ReviveBeacons beacons) {
        this.packs = packs;
        this.beacons = beacons;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        packs.send(event.getPlayer());
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        if (packs.onStatus(event)) beacons.updateTextures(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        packs.forget(event.getPlayer());
    }
}
