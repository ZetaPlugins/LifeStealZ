package com.zetaplugins.lifestealz.plugin.death;

import com.zetaplugins.lifestealz.core.death.DeathContext;
import com.zetaplugins.lifestealz.core.death.DeathResolver;
import com.zetaplugins.lifestealz.core.death.Participant;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.region.Regions;
import com.zetaplugins.lifestealz.plugin.session.ParticipantFactory;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

@EventListener
public final class DeathListener implements Listener {
    private final DeathResolver resolver = new DeathResolver();
    private final StorageService storage;
    private final SettingsService settings;
    private final ParticipantFactory participants;
    private final Regions regions;
    private final EffectExecutor executor;
    private final CommandSupport support;
    private final Logger logger;

    public DeathListener(StorageService storage, SettingsService settings, ParticipantFactory participants,
                         Regions regions, EffectExecutor executor, CommandSupport support, Logger logger) {
        this.storage = storage;
        this.settings = settings;
        this.participants = participants;
        this.regions = regions;
        this.executor = executor;
        this.support = support;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Optional<UUID> npcOwner = CombatLogNpcs.owner(victim);
        if (npcOwner.isPresent()) {
            onNpcDeath(event, npcOwner.get());
            return;
        }
        // Other NPCs and fake players have no session.
        storage.players().session(victim.getUniqueId()).ifPresent(record -> snapshot(event).resolve(record));
    }

    /**
     * The player has left, so their data has to be loaded first. That is why this can't remove the vanilla death
     * message if the player is eliminated: by then, it has already been sent.
     */
    private void onNpcDeath(PlayerDeathEvent event, UUID owner) {
        Death death = snapshot(event);
        storage.players().find(owner).whenComplete((found, error) -> {
            if (error != null) {
                logger.log(Level.SEVERE, "Could not load the owner of a killed combat-log NPC (" + owner + ")", error);
                return;
            }
            found.filter(record -> !record.isEliminated())
                    .ifPresent(record -> support.onServerThread(() -> death.resolve(record)));
        });
    }

    private Death snapshot(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();
        PlayerRecord killerRecord = killer == null ? null : storage.players().session(killer.getUniqueId()).orElse(null);
        if (killerRecord == null) killer = null;
        return new Death(victim, killer, killerRecord, Instant.now(), regions.allowsHeartLoss(victim),
                killer != null && sameAddress(victim, killer), DeathScene.of(event, killer));
    }

    /** What has to be captured at the moment of death. */
    private final class Death {
        private final Player victim;
        private final Player killer;
        private final PlayerRecord killerRecord;
        private final Instant time;
        private final boolean heartLossAllowed;
        private final boolean sameAddress;
        private final DeathScene scene;

        /** @param killer null if there is none, like {@code killerRecord} */
        Death(Player victim, Player killer, PlayerRecord killerRecord, Instant time, boolean heartLossAllowed,
              boolean sameAddress, DeathScene scene) {
            this.victim = victim;
            this.killer = killer;
            this.killerRecord = killerRecord;
            this.time = time;
            this.heartLossAllowed = heartLossAllowed;
            this.sameAddress = sameAddress;
            this.scene = scene;
        }

        /** @param record the player who loses the hearts */
        void resolve(PlayerRecord record) {
            // The killer may have gained hearts or left since an NPC died.
            Participant killerParticipant = killer == null ? null : participants.of(killer,
                    storage.players().session(killer.getUniqueId()).orElse(killerRecord), time);
            DeathContext context = new DeathContext(participants.of(victim, record, time), killerParticipant, time,
                    heartLossAllowed, sameAddress);
            executor.apply(resolver.resolve(context, settings.get().rules()).effects(), scene);
        }
    }

    private static boolean sameAddress(Player a, Player b) {
        String addressA = address(a);
        return addressA != null && Objects.equals(addressA, address(b));
    }

    private static String address(Player player) {
        InetSocketAddress socket = player.getAddress();
        return socket == null || socket.getAddress() == null ? null : socket.getAddress().getHostAddress();
    }
}
