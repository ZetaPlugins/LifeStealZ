package com.zetaplugins.lifestealz.plugin.migration;

import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Translates the config.yml of v2, where most settings had other names and some another unit. */
public final class V2Config {
    private record Setting(String v2, String v3) {}

    /** Settings that mean the same in both versions. */
    private static final List<Setting> SETTINGS = List.of(
            same("lang"),
            same("checkForUpdates"),
            new Setting("startHearts", "hearts.start"),
            new Setting("maxHearts", "hearts.max"),
            new Setting("minHearts", "hearts.min"),
            new Setting("reviveHearts", "hearts.revive"),
            new Setting("maxRevives", "hearts.maxRevives"),
            new Setting("enforceMaxHeartsOnAdminCommands", "hearts.enforceMaxOnAdminCommands"),
            new Setting("heartsPerKill", "death.heartsPerKill"),
            new Setting("heartsPerNaturalDeath", "death.heartsPerNaturalDeath"),
            new Setting("looseHeartsToPlayer", "death.loseHeartsToPlayers"),
            new Setting("looseHeartsToNature", "death.loseHeartsToNature"),
            new Setting("dropHeartsPlayer", "death.dropHeartsOnKill"),
            new Setting("dropHeartsNatural", "death.dropHeartsOnNaturalDeath"),
            new Setting("dropHeartsIfMax", "death.dropHeartsIfKillerAtMax"),
            new Setting("announceElimination", "elimination.announce"),
            new Setting("heartRewardOnElimination", "elimination.rewardKiller"),
            new Setting("eliminationCommands", "elimination.commands"),
            same("heartGainCooldown.enabled"),
            same("heartGainCooldown.dropOnCooldown"),
            same("heartGainCooldown.preventPickup"),
            same("antiAlt.enabled"),
            same("antiAlt.logAttempt"),
            same("antiAlt.preventKill"),
            same("antiAlt.sendMessage"),
            same("antiAlt.commands"),
            same("gracePeriod.enabled"),
            same("gracePeriod.duration"),
            new Setting("gracePeriod.looseHearts", "gracePeriod.loseHearts"),
            same("gracePeriod.gainHearts"),
            same("gracePeriod.useHearts"),
            new Setting("bypassPermission.looseHearts", "bypass.loseHearts"),
            new Setting("bypassPermission.gainHearts", "bypass.gainHearts"),
            new Setting("bypassPermission.useHearts", "bypass.useHearts"),
            new Setting("heartItem.withdraw", "heartItems.withdraw"),
            new Setting("heartItem.kill", "heartItems.kill"),
            new Setting("heartItem.naturalDeath", "heartItems.naturalDeath"),
            new Setting("heartItem.heartGainCooldown", "heartItems.heartGainCooldown"),
            new Setting("heartItem.maxHearts", "heartItems.maxHearts"),
            new Setting("healOnHeartUse", "heartUse.heal"),
            new Setting("playTotemEffect", "heartUse.totemEffect"),
            new Setting("heartuseCommands", "heartUse.commands"),
            new Setting("minWithdrawHearts", "withdraw.minRemainingHearts"),
            new Setting("allowDyingFromWithdraw", "withdraw.allowElimination"),
            new Setting("gracePeriod.allowWithdraw", "withdraw.duringGracePeriod"),
            new Setting("reviveStartCommands", "revival.startCommands"),
            new Setting("reviveuseCommands", "revival.commands"),
            new Setting("showBossbar", "revival.bossbar.enabled"),
            new Setting("bossbarColor", "revival.bossbar.color"),
            new Setting("bossbarStyle", "revival.bossbar.style"),
            same("preventCustomItemsInItemFrames"),
            same("webhook.elimination"),
            same("webhook.revive"),
            same("webhook.url"));

    /** Other settings that only exist in v2. */
    private static final List<String> ONLY_IN_V2 = List.of("disablePlayerBanOnElimination", "heartCooldown",
            "heartGainCooldown.cooldown", "bypassPermission.enabled", "heartItem.default",
            "preventTotems", "preventCrystalPVP", "preventRespawnAnchors", "preventBeds");

    private static final List<String> ONLY_IN_V3 = List.of("hearts", "death", "elimination", "heartItems", "heartUse",
            "withdraw", "revival", "bypass");

    private V2Config() {}

    private static Setting same(String path) {
        return new Setting(path, path);
    }

    /** Whether a config.yml has settings of v2 and none of the sections that are new in v3. */
    public static boolean isV2(ConfigurationSection config) {
        if (ONLY_IN_V3.stream().anyMatch(config::isConfigurationSection)) return false;
        return ONLY_IN_V2.stream().anyMatch(config::contains)
                || SETTINGS.stream().anyMatch(s -> !s.v2().equals(s.v3()) && config.contains(s.v2()));
    }

    /**
     * Copies the settings of v2 into a default v3 config.
     *
     * @param itemIds  the items in items.yml
     * @param warnings receives what behaves differently than in v2
     */
    static void convert(ConfigurationSection v2, ConfigurationSection v3, Collection<String> itemIds, Consumer<String> warnings) {
        for (Setting setting : SETTINGS) {
            if (v2.isSet(setting.v2())) v3.set(setting.v3(), read(v2, setting.v2(), v3.get(setting.v3())));
        }

        if (v2.getBoolean("disablePlayerBanOnElimination")) v3.set("elimination.mode", "RESPAWN");
        // v2 treated this as off if it was missing.
        v3.set("bypass.enabled", v2.getBoolean("bypassPermission.enabled", false));
        if (v2.isSet("heartCooldown")) v3.set("heartUse.cooldown", seconds(v2.getLong("heartCooldown")));
        if (v2.isSet("heartGainCooldown.cooldown")) {
            v3.set("heartGainCooldown.duration", seconds(v2.getLong("heartGainCooldown.cooldown")));
        }
        v3.set("gracePeriod.pvp", v2.getBoolean("gracePeriod.damageFromPlayers") && v2.getBoolean("gracePeriod.damageToPlayers"));
        v3.set("revival.bossbar.color", constant(BarColor.class, v3.getString("revival.bossbar.color"), BarColor.RED));
        v3.set("revival.bossbar.style", constant(BarStyle.class, v3.getString("revival.bossbar.style"), BarStyle.SOLID));

        fixLimits(v3, warnings);
        fixHeartItems(v2, v3, itemIds, warnings);
        warnAboutRemoved(v2, warnings);
    }

    /** Reads a value with the type of its default, like v2 did, which ignored values of another type. */
    private static Object read(ConfigurationSection v2, String path, Object fallback) {
        return switch (fallback) {
            case Boolean b -> v2.getBoolean(path, b);
            case Integer i -> v2.getInt(path, i);
            case List<?> ignored -> v2.getStringList(path);
            default -> v2.getString(path, String.valueOf(fallback));
        };
    }

    /** Rounded up, so that a short cooldown doesn't disappear. */
    private static long seconds(long millis) {
        return millis <= 0 ? 0 : (millis - 1) / 1000 + 1;
    }

    private static <E extends Enum<E>> String constant(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name.toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            return fallback.name();
        }
    }

    /** v3 refuses to start with limits that contradict each other, which v2 accepted. */
    private static void fixLimits(ConfigurationSection v3, Consumer<String> warnings) {
        for (String path : List.of("hearts.min", "death.heartsPerKill", "death.heartsPerNaturalDeath",
                "withdraw.minRemainingHearts", "gracePeriod.duration")) {
            raise(v3, path, 0, warnings);
        }
        int lowest = v3.getInt("hearts.min") + 1;
        raise(v3, "hearts.start", lowest, warnings);
        raise(v3, "hearts.revive", lowest, warnings);
        raise(v3, "hearts.max", v3.getInt("hearts.start"), warnings);
    }

    private static void raise(ConfigurationSection v3, String path, int minimum, Consumer<String> warnings) {
        int value = v3.getInt(path);
        if (value >= minimum) return;
        v3.set(path, minimum);
        warnings.accept(path + " was " + value + ", but has to be at least " + minimum + " now. It has been set to " + minimum + ".");
    }

    private static void fixHeartItems(ConfigurationSection v2, ConfigurationSection v3, Collection<String> itemIds,
                                      Consumer<String> warnings) {
        if (itemIds.isEmpty()) return;
        String general = v2.getString("heartItem.default", "defaultheart");
        String replacement = itemIds.contains(general) ? general
                : itemIds.contains("defaultheart") ? "defaultheart" : itemIds.iterator().next();
        for (String use : List.of("withdraw", "kill", "naturalDeath", "heartGainCooldown", "maxHearts")) {
            String path = "heartItems." + use;
            String id = v3.getString(path);
            if (itemIds.contains(id)) continue;
            v3.set(path, replacement);
            warnings.accept(path + " was '" + id + "', which is not in items.yml. It has been set to '" + replacement + "'.");
        }
    }

    private static void warnAboutRemoved(ConfigurationSection v2, Consumer<String> warnings) {
        for (String path : List.of("preventTotems", "preventCrystalPVP", "preventRespawnAnchors", "preventBeds")) {
            if (v2.getBoolean(path)) warnings.accept(path + " was on, but no longer exists.");
        }
        if (!v2.getBoolean("gracePeriod.enabled")) return;
        if (v2.getBoolean("gracePeriod.damageFromPlayers") != v2.getBoolean("gracePeriod.damageToPlayers")) {
            warnings.accept("gracePeriod.damageFromPlayers and damageToPlayers have been replaced by gracePeriod.pvp, which"
                    + " applies to both directions. It has been turned off.");
        }
        if (v2.getBoolean("gracePeriod.announce", true) || v2.getBoolean("gracePeriod.playSound", true)) {
            warnings.accept("Players are no longer notified when their grace period ends (gracePeriod.announce and playSound).");
        }
        for (String path : List.of("gracePeriod.startCommands", "gracePeriod.endCommands")) {
            if (!v2.getStringList(path).isEmpty()) warnings.accept(path + " no longer exists. The commands won't be run.");
        }
    }
}
