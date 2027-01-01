package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.death.DeathEffect.HeartItemKind;
import com.zetaplugins.lifestealz.core.item.HeartWithdrawal;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import net.kyori.adventure.bossbar.BossBar;

import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * @param droppedHearts           item to drop in each situation
 * @param preventPickupOnCooldown whether players on heart gain cooldown can't pick up hearts
 */
public record ItemSettings(
        ItemCatalog catalog,
        Map<HeartItemKind, CustomItem> droppedHearts,
        HeartConsumption heartUse,
        Withdrawal withdrawal,
        Revival revival,
        boolean preventPickupOnCooldown,
        boolean preventInItemFrames
) {
    public record HeartConsumption(Duration cooldown, boolean heal, boolean totemEffect, List<String> commands,
                                   boolean inGracePeriod, boolean withBypass) {}

    /** @param item what the withdrawn hearts are turned into */
    public record Withdrawal(HeartWithdrawal rules, CustomItem item, boolean inGracePeriod) {}

    /** @param bossbar shown while a beacon is reviving someone, or empty for none */
    public record Revival(List<String> startCommands, List<String> commands, Optional<BossbarStyle> bossbar) {}

    public record BossbarStyle(BossBar.Color color, BossBar.Overlay overlay) {}

    static ItemSettings from(MainConfig c, LifestealSettings rules, ItemCatalog catalog) {
        if (c.heartUse.cooldown < 0) throw new IllegalArgumentException("config.yml: heartUse.cooldown must be at least 0");
        if (c.withdraw.minRemainingHearts < 0) throw new IllegalArgumentException("config.yml: withdraw.minRemainingHearts must be at least 0");

        Map<HeartItemKind, CustomItem> dropped = new EnumMap<>(HeartItemKind.class);
        for (HeartItemKind kind : HeartItemKind.values()) {
            String key = switch (kind) {
                case KILL -> "kill";
                case NATURAL_DEATH -> "naturalDeath";
                case HEART_GAIN_COOLDOWN -> "heartGainCooldown";
                case MAX_HEARTS -> "maxHearts";
            };
            String id = switch (kind) {
                case KILL -> c.heartItems.kill;
                case NATURAL_DEATH -> c.heartItems.naturalDeath;
                case HEART_GAIN_COOLDOWN -> c.heartItems.heartGainCooldown;
                case MAX_HEARTS -> c.heartItems.maxHearts;
            };
            dropped.put(kind, heartItem(catalog, key, id));
        }

        // Respawning gives hearts back, so withdrawing the last ones over and over would be free.
        boolean allowElimination = c.withdraw.allowElimination && rules.elimination().mode() != EliminationMode.RESPAWN;
        Withdrawal withdrawal = new Withdrawal(
                new HeartWithdrawal(c.withdraw.minRemainingHearts, rules.hearts().min(), allowElimination),
                heartItem(catalog, "withdraw", c.heartItems.withdraw),
                c.withdraw.duringGracePeriod);

        MainConfig.Bossbar bossbar = c.revival.bossbar;
        return new ItemSettings(
                catalog,
                Map.copyOf(dropped),
                new HeartConsumption(Duration.ofSeconds(c.heartUse.cooldown), c.heartUse.heal, c.heartUse.totemEffect,
                        List.copyOf(c.heartUse.commands), c.gracePeriod.useHearts, c.bypass.useHearts),
                withdrawal,
                new Revival(List.copyOf(c.revival.startCommands), List.copyOf(c.revival.commands), bossbar.enabled
                        ? Optional.of(new BossbarStyle(BossBar.Color.valueOf(bossbar.color.name()), overlay(bossbar)))
                        : Optional.empty()),
                c.heartGainCooldown.preventPickup,
                c.preventCustomItemsInItemFrames);
    }

    private static CustomItem heartItem(ItemCatalog catalog, String key, String id) {
        return catalog.find(id).orElseThrow(() -> new IllegalArgumentException(
                "config.yml: heartItems." + key + ": there is no item '" + id + "' in items.yml"));
    }

    private static BossBar.Overlay overlay(MainConfig.Bossbar bossbar) {
        return switch (bossbar.style) {
            case SOLID -> BossBar.Overlay.PROGRESS;
            case SEGMENTED_6 -> BossBar.Overlay.NOTCHED_6;
            case SEGMENTED_10 -> BossBar.Overlay.NOTCHED_10;
            case SEGMENTED_12 -> BossBar.Overlay.NOTCHED_12;
            case SEGMENTED_20 -> BossBar.Overlay.NOTCHED_20;
        };
    }
}
