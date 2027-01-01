package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** Prevents PvP if the attacker or the victim is in a grace period. */
@EventListener
public final class GracePeriodPvpListener implements Listener {
    private final StorageService storage;
    private final SettingsService settings;
    private final GracePeriods gracePeriods;
    private final Messages messages;

    public GracePeriodPvpListener(StorageService storage, SettingsService settings, GracePeriods gracePeriods, Messages messages) {
        this.storage = storage;
        this.settings = settings;
        this.gracePeriods = gracePeriods;
        this.messages = messages;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (settings.get().gracePeriodPvp() || !(event.getEntity() instanceof Player victim)) return;
        Player attacker = attacker(event);
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) return;

        // NPCs and fake players have no session.
        Optional<PlayerRecord> victimRecord = storage.players().session(victim.getUniqueId());
        Optional<PlayerRecord> attackerRecord = storage.players().session(attacker.getUniqueId());
        if (victimRecord.isEmpty() || attackerRecord.isEmpty()) return;

        Instant now = Instant.now();
        if (!gracePeriods.isActive(victimRecord.get(), now) && !gracePeriods.isActive(attackerRecord.get(), now)) return;
        event.setCancelled(true);
        messages.send(attacker, "noDamageInGracePeriod", Map.of());
    }

    /** @return the player behind the damage, also if it was dealt by e.g. their arrow, TNT or wolf; null if there is none */
    private static Player attacker(EntityDamageByEntityEvent event) {
        Entity cause = event.getDamageSource().getCausingEntity();
        if (cause == null) cause = event.getDamager();
        if (cause instanceof Tameable pet && pet.getOwner() instanceof Player owner) return owner;
        return cause instanceof Player player ? player : null;
    }
}
