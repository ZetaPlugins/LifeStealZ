package com.zetaplugins.lifestealz.plugin.placeholder;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.HeartConsumer;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.GracePeriods;
import com.zetaplugins.lifestealz.plugin.session.ParticipantFactory;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.integration.papi.annotation.Papi;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.function.Function;

/**
 * The {@code %lifestealz_...%} placeholders for PlaceholderAPI, with the same names as in v2.
 *
 * <p>Only for online players: placeholders are often requested every tick, so they must not access the database.
 * Other plugins may request them from any thread.
 */
@Service
public final class Placeholders {
    private static final String NO_DATA = "PlayerNotFound";

    private final StorageService storage;
    private final SettingsService settings;
    private final ParticipantFactory participants;
    private final GracePeriods gracePeriods;
    private final HeartConsumer hearts;

    public Placeholders(StorageService storage, SettingsService settings, ParticipantFactory participants,
                        GracePeriods gracePeriods, HeartConsumer hearts) {
        this.storage = storage;
        this.settings = settings;
        this.participants = participants;
        this.gracePeriods = gracePeriods;
        this.hearts = hearts;
    }

    @Papi(identifier = "name")
    public String name(Player player) {
        return player.getName();
    }

    @Papi(identifier = "hearts")
    public String hearts(Player player) {
        return fromRecord(player, record -> record.maxHealth().hearts());
    }

    /** Rounded up, so that only dead players have 0. */
    @Papi(identifier = "health")
    public String health(Player player) {
        return String.valueOf((int) Math.ceil(player.getHealth() / 2));
    }

    @Papi(identifier = "maxhearts")
    public String maxHearts(Player player) {
        return String.valueOf(ParticipantFactory.healthCap(player, settings.get().rules().hearts().max()).hearts());
    }

    @Papi(identifier = "revived")
    public String revived(Player player) {
        return fromRecord(player, PlayerRecord::timesRevived);
    }

    /** -1 means unlimited. */
    @Papi(identifier = "maxrevives")
    public String maxRevives() {
        return String.valueOf(settings.get().revivePolicy().maxRevives());
    }

    @Papi(identifier = "isInGracePeriod")
    public String isInGracePeriod(Player player) {
        return fromRecord(player, record -> gracePeriods.isActive(record, Instant.now()));
    }

    /** -1 if there is no grace period on this server, ∞ if the global one lasts until an admin stops it. */
    @Papi(identifier = "gracePeriodRemaining")
    public String gracePeriodRemaining(Player player) {
        Instant now = Instant.now();
        if (gracePeriods.globalLastsUntilStopped()) return "∞";
        if (!settings.get().gracePeriodEnabled() && gracePeriods.globalLeft(now).isZero()) return "-1";
        return fromRecord(player, record -> Messages.display(gracePeriods.left(record, now)));
    }

    @Papi(identifier = "hasBypass")
    public String hasBypass(Player player) {
        return String.valueOf(participants.hasBypass(player));
    }

    /** Time until the player can use a heart item again. */
    @Papi(identifier = "heartCooldown")
    public String heartCooldown(Player player) {
        return Messages.display(hearts.cooldownLeft(player.getUniqueId(), Instant.now()));
    }

    private String fromRecord(Player player, Function<PlayerRecord, Object> value) {
        // NPCs and other fake players have no data.
        return storage.players().session(player.getUniqueId()).map(value).map(String::valueOf).orElse(NO_DATA);
    }
}
