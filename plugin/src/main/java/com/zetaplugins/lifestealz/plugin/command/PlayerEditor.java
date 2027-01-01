package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/** Changes the players selected by a command argument: a name or UUID, {@code +} (online) or {@code *} (everyone). */
@Service
public final class PlayerEditor {
    public static final String ONLINE = "+";
    public static final String EVERYONE = "*";

    private final StorageService storage;

    public PlayerEditor(StorageService storage) {
        this.storage = storage;
    }

    /**
     * @param known     false if a single player was given and they aren't stored, or the name is ambiguous
     * @param changed   new records of the changed players
     * @param unchanged the single player that was given, if the change left them untouched
     * @param ambiguous the players sharing the given name, if there are several; none of them was changed
     */
    public record Result(boolean known, List<PlayerRecord> changed, Optional<PlayerRecord> unchanged,
                         List<PlayerRecord> ambiguous) {
        static final Result UNKNOWN = new Result(false, List.of(), Optional.empty(), List.of());

        static Result of(List<PlayerRecord> changed) {
            return new Result(true, changed, Optional.empty(), List.of());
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
            default -> editSingle(target, change);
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

    private CompletableFuture<Result> editSingle(String nameOrId, UnaryOperator<PlayerRecord> change) {
        return storage.players().lookup(nameOrId).thenCompose(found -> switch (found.size()) {
            case 0 -> CompletableFuture.completedFuture(Result.UNKNOWN);
            case 1 -> edit(found.getFirst().id(), change);
            default -> CompletableFuture.completedFuture(new Result(false, List.of(), Optional.empty(), found));
        });
    }

    /** Like {@link #edit(String, UnaryOperator)} for a single player. May be called on any thread. */
    public CompletableFuture<Result> edit(UUID id, UnaryOperator<PlayerRecord> change) {
        AtomicReference<PlayerRecord> before = new AtomicReference<>();
        return storage.players().modify(id, remembering(before, change)).thenApply(result -> {
            if (result.isEmpty()) return Result.UNKNOWN;
            PlayerRecord after = result.get();
            return after == before.get()
                    ? new Result(true, List.of(), Optional.of(after), List.of())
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
