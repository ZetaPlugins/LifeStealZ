package com.zetaplugins.lifestealz.plugin.death;

import com.zetaplugins.lifestealz.core.death.DeathEffect;
import com.zetaplugins.lifestealz.core.death.DeathEffect.*;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.EliminationEnforcer;
import com.zetaplugins.lifestealz.plugin.session.HeartGainCooldowns;
import com.zetaplugins.lifestealz.plugin.session.PlayerHealth;
import com.zetaplugins.lifestealz.plugin.webhook.Webhooks;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
public final class EffectExecutor {
    private final JavaPlugin plugin;
    private final StorageService storage;
    private final Messages messages;
    private final HeartItems heartItems;
    private final HeartGainCooldowns cooldowns;
    private final EliminationEnforcer enforcer;
    private final Webhooks webhooks;
    private final CommandSupport support;
    private final Logger logger;

    public EffectExecutor(JavaPlugin plugin,
                          StorageService storage,
                          Messages messages,
                          HeartItems heartItems,
                          HeartGainCooldowns cooldowns,
                          EliminationEnforcer enforcer,
                          Webhooks webhooks,
                          CommandSupport support,
                          Logger logger) {
        this.plugin = plugin;
        this.storage = storage;
        this.messages = messages;
        this.heartItems = heartItems;
        this.cooldowns = cooldowns;
        this.enforcer = enforcer;
        this.webhooks = webhooks;
        this.support = support;
        this.logger = logger;
    }

    void apply(List<DeathEffect> effects, DeathScene scene) {
        for (DeathEffect effect : effects) {
            try {
                apply(effect, scene);
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "Failed to apply " + effect, e);
            }
        }
    }

    private void apply(DeathEffect effect, DeathScene scene) {
        switch (effect) {
            case SetMaxHealth set -> change(set.player(), r -> r.withMaxHealth(set.value()),
                    record -> online(set.player()).ifPresent(p -> PlayerHealth.setMax(p, record.maxHealth())));
            case Heal heal -> online(heal.player()).ifPresent(p -> PlayerHealth.heal(p, heal.amount()));
            case RecordHeartGain gain -> cooldowns.record(gain.player(), gain.at());
            case DropHearts drop -> dropHearts(drop, scene);
            case Eliminate eliminate -> change(eliminate.player(), r -> r.eliminated(Instant.now()), record -> {
                // SPECTATOR is applied when the player respawns (see SessionListener).
                if (eliminate.mode() == EliminationMode.BAN) online(eliminate.player()).ifPresent(p -> enforcer.kick(p, record));
            });
            case Message message -> online(message.recipient())
                    .ifPresent(p -> messages.send(p, message.key(), message.placeholders()));
            case Broadcast broadcast -> messages.broadcast(broadcast.key(), broadcast.placeholders());
            case SuppressDeathMessage ignored -> scene.event().deathMessage(null);
            // Next tick, like v2, so commands never run in the middle of the death event.
            case RunConsoleCommands commands -> Bukkit.getScheduler().runTask(plugin, () ->
                    commands.commands().forEach(c -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c)));
            case LogAltKill alt -> logger.info("[ALT WARNING] " + alt.killerName() + " killed " + alt.victimName()
                    + " from the same IP address (probably an alt account).");
            case EliminationWebhook webhook -> webhooks.eliminated(webhook.victimName(), webhook.killerName());
        }
    }

    /** @param inGame applies the new record to an online player */
    private void change(UUID player, UnaryOperator<PlayerRecord> change, Consumer<PlayerRecord> inGame) {
        Optional<PlayerRecord> session = storage.players().update(player, change);
        if (session.isPresent()) {
            inGame.accept(session.get());
            return;
        }
        // The owner of a combat-log NPC, or a killer who has just left. They may be joining right now.
        storage.players().modify(player, change).whenComplete((stored, error) -> {
            if (error != null) logger.log(Level.SEVERE, "Could not change the hearts of " + player, error);
            else stored.ifPresent(record -> support.onServerThread(() -> support.syncOnline(List.of(record))));
        });
    }

    private void dropHearts(DropHearts drop, DeathScene scene) {
        Location location = drop.site() == DropSite.KILLER ? scene.killerLocation() : scene.victimLocation();
        ItemStack item = heartItems.create(drop.kind());
        for (int i = 0; i < drop.amount(); i++) location.getWorld().dropItemNaturally(location, item.clone());
    }

    private static Optional<Player> online(UUID id) {
        return Optional.ofNullable(Bukkit.getPlayer(id));
    }
}
