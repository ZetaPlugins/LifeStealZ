package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.config.ItemSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.item.ItemType;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.pack.ResourcePacks;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.PreDestroy;
import com.zetaplugins.zetacore.di.annotation.Service;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The placed revive beacons in loaded chunks and the revives going on at them. Server thread only. */
@Service(eagerlyLoad = true)
public final class ReviveBeacons {
    private final JavaPlugin plugin;
    private final BeaconBlocks blocks;
    private final Revivals revivals;
    private final SettingsService settings;
    private final Messages messages;
    private final ItemStacks stacks;
    private final ResourcePacks packs;
    private final Map<Location, BeaconEffects> effects = new HashMap<>();
    private final Map<Location, Revive> revives = new HashMap<>();

    /** One revive in progress. Counts down once per second. */
    private final class Revive {
        final Location location;
        final Player reviver;
        final PlayerRecord target;
        final int seconds;
        final BossBar bossbar;
        BukkitTask timer;
        int secondsLeft;

        Revive(Location location, Player reviver, PlayerRecord target, int seconds) {
            this.location = location;
            this.reviver = reviver;
            this.target = target;
            this.seconds = seconds;
            this.secondsLeft = seconds;
            this.bossbar = settings.get().items().revival().bossbar()
                    .map(style -> BossBar.bossBar(title(), 1, style.color(), style.overlay())).orElse(null);
        }

        void tick() {
            if (secondsLeft <= 0) {
                complete(this);
                return;
            }
            if (bossbar != null) {
                bossbar.name(title());
                bossbar.progress((float) secondsLeft / seconds);
                Bukkit.getOnlinePlayers().forEach(player -> player.showBossBar(bossbar)); // including new ones
            }
            secondsLeft--;
        }

        void stop() {
            if (timer != null) timer.cancel();
            if (bossbar != null) Bukkit.getOnlinePlayers().forEach(player -> player.hideBossBar(bossbar));
            // Keep the chunk loaded if another beacon in it is still reviving.
            if (revives.keySet().stream().noneMatch(other -> other.getChunk().equals(location.getChunk()))) {
                location.getChunk().removePluginChunkTicket(plugin);
            }
        }

        private Component title() {
            Duration left = Duration.ofSeconds(secondsLeft);
            String x = String.valueOf(location.getBlockX());
            String y = String.valueOf(location.getBlockY());
            String z = String.valueOf(location.getBlockZ());
            return messages.component("reviveBossbarTitle", Map.of(
                    "&target&", target.name(),
                    "&remainingD&", left.toDays(),
                    "&remainingH&", twoDigits(left.toHoursPart()),
                    "&remainingM&", twoDigits(left.toMinutesPart()),
                    "&remainingS&", twoDigits(left.toSecondsPart()),
                    "&location&", x + ", " + y + ", " + z,
                    "&locationX&", x,
                    "&locationY&", y,
                    "&locationZ&", z));
        }
    }

    ReviveBeacons(JavaPlugin plugin, BeaconBlocks blocks, Revivals revivals, SettingsService settings, Messages messages,
                  ItemStacks stacks, ResourcePacks packs) {
        this.plugin = plugin;
        this.blocks = blocks;
        this.revivals = revivals;
        this.settings = settings;
        this.messages = messages;
        this.stacks = stacks;
        this.packs = packs;
    }

    @PostConstruct
    void loadAll() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) load(chunk);
        }
    }

    @PreDestroy
    void unloadAll() {
        List<Revive> running = List.copyOf(revives.values());
        revives.clear();
        running.forEach(Revive::stop);
        effects.values().forEach(effect -> effect.remove(false));
        effects.clear();
    }

    void load(Chunk chunk) {
        for (Block block : blocks.in(chunk)) showEffects(block);
    }

    void unload(Chunk chunk) {
        effects.entrySet().removeIf(entry -> {
            Location location = entry.getKey();
            boolean inChunk = location.getWorld().equals(chunk.getWorld())
                    && location.getBlockX() >> 4 == chunk.getX() && location.getBlockZ() >> 4 == chunk.getZ();
            if (inChunk) entry.getValue().remove(false);
            return inChunk;
        });
    }

    void place(Block block, CustomItem item) {
        blocks.mark(block, item.id());
        showEffects(block);
    }

    /** The item a beacon was placed from; empty if it has been removed from items.yml. */
    Optional<CustomItem> item(Block block) {
        return blocks.itemId(block).flatMap(settings.get().items().catalog()::find)
                .filter(item -> item.type() == ItemType.REVIVE_BEACON);
    }

    boolean isReviving(Block block) {
        return revives.containsKey(block.getLocation());
    }

    void use(Player player, Block block) {
        Revive running = revives.get(block.getLocation());
        if (running != null) {
            messages.send(player, "beaconInUseInteract", Map.of("%timeLeft%", running.secondsLeft));
            return;
        }
        revivals.openMenu(player, (p, target) -> {
            p.closeInventory();
            if (canStart(p, block, target)) {
                // Someone else may have been faster while the player was looked up.
                revivals.ifRevivable(p, target.id(), current -> {
                    if (canStart(p, block, current)) start(p, block, current);
                });
            }
        });
    }

    private boolean canStart(Player player, Block block, PlayerRecord target) {
        if (!blocks.isReviveBeacon(block)) return false; // broken in the meantime
        if (isReviving(block)) {
            messages.send(player, "reviveBeaconAlreadyInUse", Map.of());
            return false;
        }
        if (revives.values().stream().anyMatch(revive -> revive.target.id().equals(target.id()))) {
            messages.send(player, "alreadyRevivingPlayer", Map.of());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
            return false;
        }
        return true;
    }

    private void start(Player player, Block block, PlayerRecord target) {
        Optional<CustomItem> item = item(block);
        if (item.isEmpty()) return;
        Location location = block.getLocation();
        int seconds = item.get().beacon().reviveSeconds();

        Revive revive = new Revive(location, player, target, seconds);
        revives.put(location, revive);
        location.getChunk().addPluginChunkTicket(plugin);
        showEffects(block);
        effects.get(location).startReviving();
        location.getWorld().playSound(location, Sound.BLOCK_BEACON_ACTIVATE, 1, 1);
        messages.send(player, "reviveBeaconStart", Map.of("%player%", target.name(), "%seconds%", seconds));
        revive.timer = Bukkit.getScheduler().runTaskTimer(plugin, revive::tick, 0, 20);
        Revivals.runCommands(settings.get().items().revival().startCommands(), player, target, location);
    }

    private void complete(Revive revive) {
        revive.timer.cancel(); // the beacon stays in use until the result is known
        Block block = revive.location.getBlock();
        if (!blocks.isReviveBeacon(block)) { // removed without a player breaking it, e.g. by a command
            remove(block);
            return;
        }
        revivals.revive(revive.reviver, revive.target.id(), revive.location, revived -> {
            if (revives.get(revive.location) != revive) return; // broken in the last moment
            remove(block);
            if (revived) {
                block.setType(Material.AIR);
                revive.location.getWorld().playSound(revive.location, Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
            } else {
                showEffects(block);
            }
        });
    }

    /** Cancels the revive at a beacon that a player is breaking, if any. */
    void breakBeacon(Player breaker, Block block) {
        Revive revive = revives.get(block.getLocation());
        remove(block);
        if (revive == null) return;
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 1, 1);
        if (revive.reviver.isOnline()) {
            messages.send(revive.reviver, "reviveBeaconBreak", Map.of("%breaker%", breaker.getName()));
        }
    }

    private void remove(Block block) {
        Revive revive = revives.remove(block.getLocation());
        if (revive != null) revive.stop();
        BeaconEffects effect = effects.remove(block.getLocation());
        if (effect != null) effect.remove(true);
    }

    private void showEffects(Block block) {
        item(block).ifPresent(item -> effects.computeIfAbsent(block.getLocation(), location -> {
            BeaconEffects effect = new BeaconEffects(plugin, location, item.beacon());
            effect.setTexture(stacks.model(item), packs::isLoaded);
            return effect;
        }));
    }

    /** Gives all beacons the texture from the current settings. */
    public void updateTextures() {
        effects.forEach((location, effect) ->
                effect.setTexture(item(location.getBlock()).map(stacks::model).orElse(null), packs::isLoaded));
    }

    /** Shows or hides the textures, depending on whether the player has the resource pack by now. */
    public void updateTextures(Player player) {
        boolean visible = packs.isLoaded(player);
        effects.values().forEach(effect -> effect.setTextureVisible(player, visible));
    }

    private static String twoDigits(int number) {
        return String.format("%02d", number);
    }
}
