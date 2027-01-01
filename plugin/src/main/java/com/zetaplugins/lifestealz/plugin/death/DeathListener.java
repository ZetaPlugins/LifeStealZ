package com.zetaplugins.lifestealz.plugin.death;

import com.zetaplugins.lifestealz.core.death.DeathContext;
import com.zetaplugins.lifestealz.core.death.DeathOutcome;
import com.zetaplugins.lifestealz.core.death.DeathResolver;
import com.zetaplugins.lifestealz.core.death.Participant;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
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

@EventListener
public final class DeathListener implements Listener {
    private final DeathResolver resolver = new DeathResolver();
    private final StorageService storage;
    private final SettingsService settings;
    private final ParticipantFactory participants;
    private final Regions regions;
    private final EffectExecutor executor;

    public DeathListener(StorageService storage, SettingsService settings, ParticipantFactory participants,
                         Regions regions, EffectExecutor executor) {
        this.storage = storage;
        this.settings = settings;
        this.participants = participants;
        this.regions = regions;
        this.executor = executor;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Optional<PlayerRecord> victimRecord = storage.players().session(victim.getUniqueId());
        if (victimRecord.isEmpty()) return; // NPCs and other fake players
        Instant now = Instant.now();

        Player killer = victim.getKiller();
        Participant killerParticipant = killer == null ? null : storage.players().session(killer.getUniqueId())
                .map(record -> participants.of(killer, record, now))
                .orElse(null);

        DeathContext context = new DeathContext(
                participants.of(victim, victimRecord.get(), now),
                killerParticipant,
                now,
                regions.allowsHeartLoss(victim),
                killerParticipant != null && sameAddress(victim, killer));

        DeathOutcome outcome = resolver.resolve(context, settings.get().rules());
        executor.apply(outcome.effects(), new DeathScene(event, victim, killerParticipant != null ? killer : null));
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
