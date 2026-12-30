package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.core.settings.LifestealSettings.HeartGainCooldown;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.HeartGainCooldowns;
import com.zetaplugins.zetacore.event.annotation.EventListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Makes picking up hearts count as gaining them for the heart gain cooldown. */
@EventListener
public final class HeartPickupListener implements Listener {
    /** The event fires every tick while standing on the item. */
    private static final Duration MESSAGE_INTERVAL = Duration.ofSeconds(1);

    private final ItemStacks stacks;
    private final SettingsService settings;
    private final HeartGainCooldowns cooldowns;
    private final Messages messages;
    private final Map<UUID, Instant> lastMessage = new HashMap<>();

    public HeartPickupListener(ItemStacks stacks, SettingsService settings, HeartGainCooldowns cooldowns, Messages messages) {
        this.stacks = stacks;
        this.settings = settings;
        this.cooldowns = cooldowns;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(PlayerAttemptPickupItemEvent event) {
        PluginSettings current = settings.get();
        HeartGainCooldown cooldown = current.rules().heartGainCooldown();
        if (!cooldown.enabled() || !current.items().preventPickupOnCooldown()) return;

        ItemStack stack = event.getItem().getItemStack();
        if (stacks.find(stack).filter(item -> item.type() == ItemType.HEART).isEmpty()) return;

        Player player = event.getPlayer();
        Instant now = Instant.now();
        Instant lastGain = cooldowns.lastGain(player.getUniqueId());
        if (lastGain != null && now.isBefore(lastGain.plus(cooldown.duration()))) {
            event.setCancelled(true);
            Instant last = lastMessage.get(player.getUniqueId());
            if (last == null || now.isAfter(last.plus(MESSAGE_INTERVAL))) {
                lastMessage.put(player.getUniqueId(), now);
                messages.send(player, "heartGainCooldown",
                        Map.of("%time%", Duration.between(now, lastGain.plus(cooldown.duration()))));
            }
        } else if (event.getRemaining() < stack.getAmount()) { // otherwise the inventory is full
            cooldowns.record(player.getUniqueId(), now);
        }
    }
}
