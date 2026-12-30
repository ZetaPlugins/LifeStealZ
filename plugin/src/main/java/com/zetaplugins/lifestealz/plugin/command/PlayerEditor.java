package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.storage.PlayerStore;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/** Changes the players selected by a command argument: a name, {@code +} (online) or {@code *} (everyone). */
@Service
public final class PlayerEditor {
    public static final String ONLINE = "+";
    public static final String EVERYONE = "*";

    private final StorageService storage;

    public PlayerEditor(StorageService storage) {
        this.storage = storage;
    }

    /**
     * @param known     false if a name was given and no such player is stored
     * @param changed   new records of the changed players
     * @param unchanged the player selected by name, if the change left them untouched
     */
    public record Result(boolean known, List<PlayerRecord> changed, Optional<PlayerRecord> unchanged) {
        static Result of(List<PlayerRecord> changed) {
            return new Result(true, changed, Optional.empty());
        }
    }

    /**
     * Must be called on the server thread. The change itself may run on the storage thread, so it must
     * not use the Bukkit API.
     *
     * @param change returns the same instance to leave a player untouched
     */
    public CompletableFuture<Result> edit(String target, UnaryOperator<PlayerRecord> change) {
        return switch (target) {
            case ONLINE -> CompletableFuture.completedFuture(Result.of(editOnline(change)));
            case EVERYONE -> storage.players().modifyAll(change).thenApply(Result::of);
            default -> editByName(target, change);
        };
    }

    private List<PlayerRecord> editOnline(UnaryOperator<PlayerRecord> change) {
        List<PlayerRecord> changed = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            AtomicReference<PlayerRecord> before = new AtomicReference<>();
            storage.players().update(player.getUniqueId(), remembering(before, change))
                    .filter(after -> after != before.get())
                    .ifPresent(changed::add);
        }
        return changed;
    }

    private CompletableFuture<Result> editByName(String name, UnaryOperator<PlayerRecord> change) {
        PlayerStore players = storage.players();
        AtomicReference<PlayerRecord> before = new AtomicReference<>();
        return players.findByName(name)
                .thenCompose(found -> found.isEmpty()
                        ? CompletableFuture.completedFuture(Optional.<PlayerRecord>empty())
                        : players.modify(found.get().id(), remembering(before, change)))
                .thenApply(result -> {
                    if (result.isEmpty()) return new Result(false, List.of(), Optional.empty());
                    PlayerRecord after = result.get();
                    return after == before.get()
                            ? new Result(true, List.of(), Optional.of(after))
                            : Result.of(List.of(after));
                });
    }

    private static UnaryOperator<PlayerRecord> remembering(AtomicReference<PlayerRecord> before, UnaryOperator<PlayerRecord> change) {
        return record -> {
            before.set(record);
            return change.apply(record);
        };
    }
}
