package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemAccess;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.item.ItemType;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Optional;

@EventListener
public final class ReviveBeaconListener implements Listener {
    private final JavaPlugin plugin;
    private final ReviveBeacons beacons;
    private final BeaconBlocks blocks;
    private final ItemStacks stacks;
    private final ItemAccess access;
    private final Messages messages;

    ReviveBeaconListener(JavaPlugin plugin, ReviveBeacons beacons, BeaconBlocks blocks, ItemStacks stacks,
                         ItemAccess access, Messages messages) {
        this.plugin = plugin;
        this.beacons = beacons;
        this.blocks = blocks;
        this.stacks = stacks;
        this.access = access;
        this.messages = messages;
    }

    // Placing and breaking run last, so that protection plugins have decided by then.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!event.canBuild()) return;
        Optional<CustomItem> item = stacks.find(event.getItemInHand()).filter(i -> i.type() == ItemType.REVIVE_BEACON);
        if (item.isEmpty()) return;
        if (access.check(event.getPlayer(), item.get())) beacons.place(event.getBlock(), item.get());
        else event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!blocks.isReviveBeacon(block)) return;
        Player player = event.getPlayer();
        Optional<CustomItem> item = beacons.item(block);

        if (beacons.isReviving(block) && item.isPresent() && !item.get().beacon().breakableWhileReviving()) {
            event.setCancelled(true);
            messages.send(player, "noReviveBeaconBreak", Map.of());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
            return;
        }
        beacons.breakBeacon(player, block);
        event.setDropItems(false);
        if (item.isPresent() && player.getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation(), stacks.create(item.get()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || !blocks.isReviveBeacon(block)) return;
        boolean denied = event.useInteractedBlock() == Event.Result.DENY;
        event.setCancelled(true); // never open the vanilla beacon menu
        if (!denied && event.getHand() == EquipmentSlot.HAND) beacons.use(event.getPlayer(), block);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(blocks::isReviveBeacon);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(blocks::isReviveBeacon);
    }

    /** E.g. a wither breaking blocks. */
    @EventHandler(ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (blocks.isReviveBeacon(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(blocks::isReviveBeacon)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(blocks::isReviveBeacon)) event.setCancelled(true);
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (event.isNewChunk()) return;
        Chunk chunk = event.getChunk();
        if (blocks.in(chunk).isEmpty()) return;
        // Entities can't be spawned while the chunk is still loading.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (chunk.isLoaded()) beacons.load(chunk);
        });
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        beacons.unload(event.getChunk());
    }
}
