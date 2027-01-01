package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.death.Participant;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.time.Duration;
import java.time.Instant;

/** Captures what the core rules need to know about a player, from permissions and in-memory state. */
@Service
public final class ParticipantFactory {
    static final String MAX_HEARTS_PREFIX = "lifestealz.maxhearts.";
    static final String BYPASS_PERMISSION = "lifestealz.bypass";

    private final SettingsService settings;
    private final HeartGainCooldowns cooldowns;

    public ParticipantFactory(SettingsService settings, HeartGainCooldowns cooldowns) {
        this.settings = settings;
        this.cooldowns = cooldowns;
    }

    /**
     * @param player an NPC if the player has logged out during combat
     * @param record the player's own data, also for an NPC
     */
    public Participant of(Player player, PlayerRecord record, Instant now) {
        PluginSettings s = settings.get();
        return new Participant(
                record.id(),
                record.name(),
                record.maxHealth(),
                healthCap(player, s.rules().hearts().max()),
                inGracePeriod(record, now, s),
                hasBypass(player),
                cooldowns.lastGain(record.id()));
    }

    public boolean hasBypass(Player player) {
        return settings.get().bypassEnabled() && player.hasPermission(BYPASS_PERMISSION);
    }

    /** The highest {@code lifestealz.maxhearts.<n>} permission, or the configured default. */
    public static Health healthCap(Player player, Health configured) {
        int highest = -1;
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            String permission = info.getPermission();
            if (!info.getValue() || !permission.startsWith(MAX_HEARTS_PREFIX)) continue;
            try {
                highest = Math.max(highest, Integer.parseInt(permission.substring(MAX_HEARTS_PREFIX.length())));
            } catch (NumberFormatException ignored) {
                // not a number, e.g. lifestealz.maxhearts.*
            }
        }
        return highest < 0 ? configured : Health.ofHearts(highest);
    }

    public static boolean inGracePeriod(PlayerRecord record, Instant now, PluginSettings s) {
        return !gracePeriodLeft(record, now, s).isZero();
    }

    /** @return zero if the player is not in their grace period */
    public static Duration gracePeriodLeft(PlayerRecord record, Instant now, PluginSettings s) {
        if (!s.gracePeriodEnabled() || record.firstJoin().equals(Instant.EPOCH)) return Duration.ZERO;
        Duration left = Duration.between(now, record.firstJoin().plus(s.gracePeriodDuration()));
        return left.isNegative() ? Duration.ZERO : left;
    }
}
