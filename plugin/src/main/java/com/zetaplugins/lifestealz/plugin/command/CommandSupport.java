package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.EliminationEnforcer;
import com.zetaplugins.zetacore.di.annotation.Service;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** What commands and items need to work with stored players: getting back to the server thread and into the game. */
@Service
public final class CommandSupport {
    private final JavaPlugin plugin;
    private final StorageService storage;
    private final Messages messages;
    private final EliminationEnforcer enforcer;
    private final Logger logger;

    public CommandSupport(JavaPlugin plugin, StorageService storage, Messages messages, EliminationEnforcer enforcer,
                          Logger logger) {
        this.plugin = plugin;
        this.storage = storage;
        this.messages = messages;
        this.enforcer = enforcer;
        this.logger = logger;
    }

    public Messages messages() {
        return messages;
    }

    /** Continues on the server thread, or tells the sender that the command failed. */
    public <T> void whenDone(CommandSender sender, CompletableFuture<T> future, Consumer<T> onSuccess) {
        whenDone(sender, future, "commandError", onSuccess);
    }

    /** @param errorKey message sent if the future fails; the cause is logged */
    public <T> void whenDone(CommandSender sender, CompletableFuture<T> future, String errorKey, Consumer<T> onSuccess) {
        future.whenComplete((value, error) -> {
            if (error != null) logger.log(Level.SEVERE, "An action of " + sender.getName() + " failed", error);
            onServerThread(() -> {
                if (error != null) messages.send(sender, errorKey, Map.of());
                else onSuccess.accept(value);
            });
        });
    }

    /**
     * Tells the sender why a name didn't lead to a single player.
     *
     * @param ambiguous the players sharing the name, or empty if the player is unknown
     */
    public void sendNotFound(CommandSender sender, List<PlayerRecord> ambiguous) {
        if (ambiguous.isEmpty()) {
            messages.send(sender, "noPlayerData", Map.of());
            return;
        }
        messages.send(sender, "ambiguousPlayer", Map.of("%player%", ambiguous.getFirst().name()));
        for (PlayerRecord player : ambiguous) {
            String id = player.id().toString();
            sender.sendMessage(Component.text("- " + id, NamedTextColor.GRAY)
                    .clickEvent(ClickEvent.copyToClipboard(id)));
        }
    }

    public void onServerThread(Runnable action) {
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, action); // otherwise the server is stopping
    }

    /** Applies stored changes to those of the players that are online. Server thread only. */
    public void syncOnline(Collection<PlayerRecord> changed) {
        for (PlayerRecord record : changed) {
            Player player = Bukkit.getPlayer(record.id());
            if (player != null) sync(player);
        }
    }

    public void syncEveryoneOnline() {
        Bukkit.getOnlinePlayers().forEach(this::sync);
    }

    private void sync(Player player) {
        // The session may have changed again since the command, so don't use the command's own result.
        storage.players().session(player.getUniqueId()).ifPresent(current -> enforcer.sync(player, current));
    }
}
