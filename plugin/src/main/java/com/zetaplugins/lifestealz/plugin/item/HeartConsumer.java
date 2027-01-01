package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.item.HeartUse;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.config.ItemSettings;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.GracePeriods;
import com.zetaplugins.lifestealz.plugin.session.ParticipantFactory;
import com.zetaplugins.lifestealz.plugin.session.PlayerHealth;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Applies heart items to the player using them. */
@Service
public final class HeartConsumer {
    /** Gives the client time to load the totem's texture. */
    private static final long TOTEM_DELAY_TICKS = 3;

    private final JavaPlugin plugin;
    private final StorageService storage;
    private final SettingsService settings;
    private final ParticipantFactory participants;
    private final GracePeriods gracePeriods;
    private final ItemStacks stacks;
    private final ItemAccess access;
    private final Messages messages;
    /** Placeholders may read this from other threads. */
    private final Map<UUID, Instant> lastUse = new ConcurrentHashMap<>();

    public HeartConsumer(JavaPlugin plugin, StorageService storage, SettingsService settings,
                         ParticipantFactory participants, GracePeriods gracePeriods, ItemStacks stacks, ItemAccess access,
                         Messages messages) {
        this.plugin = plugin;
        this.storage = storage;
        this.settings = settings;
        this.participants = participants;
        this.gracePeriods = gracePeriods;
        this.stacks = stacks;
        this.access = access;
        this.messages = messages;
    }

    public void consume(Player player, EquipmentSlot hand, CustomItem item) {
        Optional<PlayerRecord> record = storage.players().session(player.getUniqueId());
        if (record.isEmpty() || !access.check(player, item)) return;

        PluginSettings current = settings.get();
        ItemSettings.HeartConsumption rules = current.items().heartUse();
        Instant now = Instant.now();
        String refusal = refusal(player, record.get(), current, now);
        if (refusal != null) {
            messages.send(player, refusal, Map.of());
            return;
        }

        ItemStack stack = player.getInventory().getItem(hand);
        Health value = stacks.heartValue(stack, item);
        Health cap = ParticipantFactory.healthCap(player, current.rules().hearts().max());
        HeartUse use = new HeartUse(value, item.heart().minimum(), item.heart().maximum());
        Optional<HeartUse.Rejection> rejection = use.check(record.get().maxHealth(), cap);
        if (rejection.isPresent()) {
            switch (rejection.get()) {
                case ABOVE_CAP -> messages.send(player, "maxHeartLimitReached", Map.of("%limit%", cap.hearts()));
                case BELOW_ITEM_MINIMUM -> messages.send(player, "itemMinHearts", Map.of("%amount%", use.minimum().hearts()));
                case ITEM_MAXIMUM_REACHED -> messages.send(player, "itemMaxHearts",
                        Map.of("%amount%", use.maximum().orElseThrow().hearts()));
            }
            return;
        }

        stack.setAmount(stack.getAmount() - 1);
        player.getInventory().setItem(hand, stack);
        storage.players().update(player.getUniqueId(), r -> r.withMaxHealth(r.maxHealth().plus(value)))
                .ifPresent(updated -> PlayerHealth.setMax(player, updated.maxHealth()));
        lastUse.put(player.getUniqueId(), now);

        if (rules.heal()) PlayerHealth.heal(player, value);
        item.sound().ifPresent(sound -> Sounds.find(sound.sound())
                .ifPresent(s -> player.playSound(player.getLocation(), s, sound.volume(), sound.pitch())));
        if (rules.totemEffect()) playTotemEffect(player, item);
        messages.send(player, "heartconsume", Map.of("%amount%", value.hearts()));
        for (String command : rules.commands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("&player&", player.getName()));
        }
    }

    /** @return the message explaining why the player can't use any heart right now, or null if they can */
    private String refusal(Player player, PlayerRecord record, PluginSettings current, Instant now) {
        ItemSettings.HeartConsumption rules = current.items().heartUse();
        if (participants.hasBypass(player) && !rules.withBypass()) return "noHeartUseWithBypass";
        if (gracePeriods.isActive(record, now) && !rules.inGracePeriod()) return "noHeartUseInGracePeriod";
        return cooldownLeft(player.getUniqueId(), now).isZero() ? null : "heartconsumeCooldown";
    }

    /** @return time until the player can use a heart again, or zero if they can */
    public Duration cooldownLeft(UUID player, Instant now) {
        Instant last = lastUse.get(player);
        if (last == null) return Duration.ZERO;
        Duration left = Duration.between(now, last.plus(settings.get().items().heartUse().cooldown()));
        return left.isNegative() ? Duration.ZERO : left;
    }

    /** The client animates the totem it believes to be holding, so the real inventory stays untouched. */
    private void playTotemEffect(Player player, CustomItem item) {
        ItemStack totem = new ItemStack(Material.TOTEM_OF_UNDYING);
        totem.editMeta(meta -> {
            ItemStacks.setModel(meta, "totem", 0);
            meta.setItemModel(stacks.model(item)); // the animation shows the used heart
        });
        player.sendEquipmentChange(player, EquipmentSlot.OFF_HAND, totem);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            player.playEffect(EntityEffect.TOTEM_RESURRECT);
            player.sendEquipmentChange(player, EquipmentSlot.OFF_HAND, player.getInventory().getItemInOffHand());
        }, TOTEM_DELAY_TICKS);
    }
}
