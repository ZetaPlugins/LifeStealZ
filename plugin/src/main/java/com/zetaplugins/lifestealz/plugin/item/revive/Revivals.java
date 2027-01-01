package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.command.PlayerEditor;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.menu.ReviveMenu;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.webhook.Webhooks;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** What revive items and revive beacons have in common. */
@Service
public final class Revivals {
    private final CommandSupport support;
    private final PlayerEditor editor;
    private final StorageService storage;
    private final SettingsService settings;
    private final Messages messages;
    private final Webhooks webhooks;

    public Revivals(CommandSupport support, PlayerEditor editor, StorageService storage, SettingsService settings,
                    Messages messages, Webhooks webhooks) {
        this.support = support;
        this.editor = editor;
        this.storage = storage;
        this.settings = settings;
        this.messages = messages;
        this.webhooks = webhooks;
    }

    /** Opens a menu of all eliminated players once they are loaded. */
    void openMenu(Player player, BiConsumer<Player, PlayerRecord> onSelect) {
        if (!Permissions.USE_REVIVE.has(player)) {
            messages.send(player, "noPermissionError", Map.of());
            return;
        }
        support.whenDone(player, storage.players().eliminated(), eliminated -> {
            if (!player.isOnline()) return;
            List<PlayerRecord> sorted = eliminated.stream()
                    .sorted(Comparator.comparing(PlayerRecord::name, String.CASE_INSENSITIVE_ORDER)).toList();
            new ReviveMenu(messages, sorted, onSelect).open(player);
        });
    }

    /** Looks the player up again and continues if they can be revived. Otherwise, the reviver is told why not. */
    void ifRevivable(CommandSender reviver, UUID target, Consumer<PlayerRecord> onRevivable) {
        support.whenDone(reviver, storage.players().find(target), found -> {
            if (found.isEmpty()) messages.send(reviver, "noPlayerData", Map.of());
            else if (settings.get().revivePolicy().canRevive(found.get())) onRevivable.accept(found.get());
            else sendRejection(reviver, found.get());
        });
    }

    /**
     * @param reviver    gets the messages; may have left the server by now
     * @param beacon     where the player is revived, or null if without a beacon
     * @param onFinished called on the server thread with whether the player was revived
     */
    void revive(Player reviver, UUID target, Location beacon, Consumer<Boolean> onFinished) {
        support.whenDone(reviver, editor.edit(target, settings.get().revivePolicy()::apply)
                // Always finish, so that nothing the caller has reserved for the revive gets lost.
                .whenComplete((result, error) -> { if (error != null) support.onServerThread(() -> onFinished.accept(false)); }),
        result -> {
            if (result.changed().isEmpty()) {
                result.unchanged().ifPresentOrElse(player -> sendRejection(reviver, player),
                        () -> messages.send(reviver, "noPlayerData", Map.of()));
                onFinished.accept(false);
                return;
            }
            PlayerRecord revived = result.changed().getFirst();
            support.syncOnline(result.changed());
            onFinished.accept(true);
            messages.send(reviver, "reviveSuccess", Map.of("%player%", revived.name()));
            runCommands(settings.get().items().revival().commands(), reviver, revived, beacon);
            webhooks.revived(revived.name(), reviver.getName());
        });
    }

    public void sendRejection(CommandSender reviver, PlayerRecord player) {
        if (player.isEliminated()) messages.send(reviver, "reviveMaxReached", Map.of("%amount%", player.timesRevived()));
        else messages.send(reviver, "onlyReviveElimPlayers", Map.of());
    }

    static void runCommands(List<String> commands, Player reviver, PlayerRecord target, Location location) {
        String x = location == null ? "null" : String.valueOf(location.getBlockX());
        String y = location == null ? "null" : String.valueOf(location.getBlockY());
        String z = location == null ? "null" : String.valueOf(location.getBlockZ());
        for (String command : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command
                    .replace("&player&", reviver.getName())
                    .replace("&target&", target.name())
                    .replace("&location&", x + ", " + y + ", " + z)
                    .replace("&locationX&", x)
                    .replace("&locationY&", y)
                    .replace("&locationZ&", z));
        }
    }
}
