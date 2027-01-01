package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Optional;

/** Marks placed beacons as revive beacons. The tags are the same as in v2. */
@Service
public final class BeaconBlocks {
    private static final String REVIVE_BEACON = "revive_beacon";

    private final NamespacedKey blockKey;
    private final NamespacedKey itemIdKey;

    BeaconBlocks(JavaPlugin plugin) {
        this.blockKey = new NamespacedKey(plugin, "custom_block");
        this.itemIdKey = new NamespacedKey(plugin, "custom_item_id_block");
    }

    void mark(Block block, String itemId) {
        if (!(block.getState() instanceof TileState state)) return;
        state.getPersistentDataContainer().set(blockKey, PersistentDataType.STRING, REVIVE_BEACON);
        state.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, itemId);
        state.update();
    }

    public boolean isReviveBeacon(Block block) {
        return itemId(block).isPresent();
    }

    /** Id of the item the block was placed from, or empty if it isn't a revive beacon. */
    Optional<String> itemId(Block block) {
        if (block.getType() != Material.BEACON || !(block.getState(false) instanceof TileState state)) return Optional.empty();
        PersistentDataContainer data = state.getPersistentDataContainer();
        if (!REVIVE_BEACON.equals(data.get(blockKey, PersistentDataType.STRING))) return Optional.empty();
        return Optional.of(data.getOrDefault(itemIdKey, PersistentDataType.STRING, ""));
    }

    List<Block> in(Chunk chunk) {
        return chunk.getTileEntities(this::isReviveBeacon, false).stream().map(state -> state.getBlock()).toList();
    }
}
