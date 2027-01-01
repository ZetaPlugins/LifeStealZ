package com.zetaplugins.lifestealz.plugin.migration;

import com.zetaplugins.lifestealz.plugin.item.revive.BeaconBlocks;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * v2 saved the glass and laser around revive beacons with the world and often left them behind. They would overlap with
 * ours and stay after the beacon is broken. Ours are never saved, so every saved one at a beacon is from v2.
 */
@EventListener
public final class V2BeaconDisplays implements Listener {
    /** Where v2 put the glass, the outer and the inner laser, from the corner of the block. */
    private static final List<Double> OFFSETS = List.of(0.0, 0.25, 0.35);

    private final JavaPlugin plugin;
    private final BeaconBlocks blocks;

    public V2BeaconDisplays(JavaPlugin plugin, BeaconBlocks blocks) {
        this.plugin = plugin;
        this.blocks = blocks;
        Bukkit.getWorlds().forEach(world -> world.getEntitiesByClass(BlockDisplay.class).forEach(this::removeIfLeftover));
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        List<Entity> displays = event.getEntities().stream().filter(entity -> entity instanceof BlockDisplay).toList();
        if (displays.isEmpty()) return;
        // The blocks may not be loaded yet.
        Bukkit.getScheduler().runTask(plugin, () -> displays.forEach(this::removeIfLeftover));
    }

    private void removeIfLeftover(Entity display) {
        if (!display.isValid() || !display.isPersistent()) return;
        Location location = display.getLocation();
        if (isFromV2(location) && location.isChunkLoaded() && blocks.isReviveBeacon(location.getBlock())) display.remove();
    }

    static boolean isFromV2(Location location) {
        double x = location.getX() - location.getBlockX();
        double z = location.getZ() - location.getBlockZ();
        return location.getY() == location.getBlockY() && Math.abs(x - z) < 1e-3
                && OFFSETS.stream().anyMatch(offset -> Math.abs(x - offset) < 1e-3);
    }
}
