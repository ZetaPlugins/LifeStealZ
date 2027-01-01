package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.storage.csv.PlayerCsv;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Player data for the plugin: an in-memory session per online player, persisted in the background.
 *
 * <h2>Lifecycle</h2>
 * Call {@link #openSession} while the player logs in (e.g. {@code AsyncPlayerPreLoginEvent}, where
 * blocking on the future is fine) and {@link #closeSession} when they leave, or when the login is
 * denied. While a session is open, the session is the source of truth for that player.
 */
public final class PlayerStore implements AutoCloseable {
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 30;

    private final PlayerRepository repository;
    private final Logger logger;
    private final ExecutorService executor;
    private final ConcurrentHashMap<UUID, PlayerRecord> sessions = new ConcurrentHashMap<>();
    private final Set<UUID> pendingFlush = ConcurrentHashMap.newKeySet();

    public PlayerStore(PlayerRepository repository, Logger logger) {
        this.repository = repository;
        this.logger = logger;
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "LifeStealZ-Storage");
            thread.setDaemon(true);
            return thread;
        });
    }

    public record ImportResult(int imported, List<String> errors) {}

    /** @param revivedSessions online players that were revived, so the caller can update them in-game */
    public record ReviveAllResult(int revived, List<PlayerRecord> revivedSessions) {}

    /**
     * Loads the player into memory, creating them with {@code newPlayer} if they were never stored,
     * and updates their stored name if it changed.
     */
    public CompletableFuture<PlayerRecord> openSession(UUID id, String name, Supplier<PlayerRecord> newPlayer) {
        return submit(() -> {
            PlayerRecord open = sessions.get(id);
            if (open != null) {
                return open.name().equals(name) ? open : update(id, r -> r.withName(name)).orElseThrow();
            }
            PlayerRecord record = repository.find(id).orElse(null);
            if (record == null) {
                record = newPlayer.get();
                if (!record.id().equals(id)) throw new IllegalArgumentException("newPlayer returned a different id");
                repository.save(record);
            } else if (!record.name().equals(name)) {
                record = record.withName(name);
                repository.save(record);
            }
            sessions.put(id, record);
            return record;
        });
    }

    /** Current data of an online player. Memory only. */
    public Optional<PlayerRecord> session(UUID id) {
        return Optional.ofNullable(sessions.get(id));
    }

    public Collection<PlayerRecord> sessions() {
        return List.copyOf(sessions.values());
    }

    /**
     * Changes an online player's data in memory and queues the write. Never blocks.
     *
     * @return the new record, or empty if the player has no open session
     */
    public Optional<PlayerRecord> update(UUID id, UnaryOperator<PlayerRecord> change) {
        PlayerRecord updated = sessions.computeIfPresent(id, (key, current) -> checked(key, change.apply(current)));
        if (updated != null) scheduleFlush(id);
        return Optional.ofNullable(updated);
    }

    /** Persists and forgets the session. Safe to call if no session is open. */
    public CompletableFuture<Void> closeSession(UUID id) {
        return submit(() -> {
            PlayerRecord record;
            while ((record = sessions.get(id)) != null) {
                repository.save(record);
                if (sessions.remove(id, record)) break;
            }
            return null;
        });
    }

    public CompletableFuture<Optional<PlayerRecord>> find(UUID id) {
        return submit(() -> {
            PlayerRecord open = sessions.get(id);
            return open != null ? Optional.of(open) : repository.find(id);
        });
    }

    /**
     * Finds the players meant by a name or a full UUID. An online player is certain to own their name, so
     * they win over offline players. Among offline players the name may be outdated, so all of them are returned.
     *
     * @return empty if the player is unknown; more than one if the name is ambiguous
     */
    public CompletableFuture<List<PlayerRecord>> lookup(String nameOrId) {
        Optional<UUID> id = parseId(nameOrId);
        if (id.isPresent()) return find(id.get()).thenApply(found -> found.stream().toList());
        return submit(() -> {
            List<PlayerRecord> online = sessions.values().stream()
                    .filter(open -> open.name().equalsIgnoreCase(nameOrId)).toList();
            if (!online.isEmpty()) return online;
            return repository.findByName(nameOrId).stream()
                    .filter(stored -> !sessions.containsKey(stored.id())) // online under another name
                    .toList();
        });
    }

    private static Optional<UUID> parseId(String text) {
        if (text.length() != 36) return Optional.empty(); // UUID.fromString also accepts shortened ids
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Changes a player's data whether they are online or not.
     *
     * @return the new record, or empty if the player is unknown
     */
    public CompletableFuture<Optional<PlayerRecord>> modify(UUID id, UnaryOperator<PlayerRecord> change) {
        return submit(() -> {
            PlayerRecord open = sessions.computeIfPresent(id, (key, current) -> checked(key, change.apply(current)));
            if (open != null) {
                repository.save(open);
                return Optional.of(open);
            }
            Optional<PlayerRecord> updated = repository.find(id).map(r -> checked(id, change.apply(r)));
            updated.ifPresent(repository::save);
            return updated;
        });
    }

    /**
     * Changes every stored player, online or offline.
     *
     * @param change returns the same instance to leave a player untouched
     * @return the new records of all players that were changed
     */
    public CompletableFuture<List<PlayerRecord>> modifyAll(UnaryOperator<PlayerRecord> change) {
        return submit(() -> modifyEach(repository::forEach, change));
    }

    /** Like {@link #modifyAll}, but only for eliminated players. */
    public CompletableFuture<List<PlayerRecord>> modifyEliminated(UnaryOperator<PlayerRecord> change) {
        return submit(() -> modifyEach(repository.eliminated()::forEach,
                player -> player.isEliminated() ? change.apply(player) : player));
    }

    /** @param stored passes on the stored players to change; those with a session are changed there instead */
    private List<PlayerRecord> modifyEach(Consumer<Consumer<PlayerRecord>> stored, UnaryOperator<PlayerRecord> change) {
        List<PlayerRecord> changed = new ArrayList<>();
        stored.accept(player -> {
            if (sessions.containsKey(player.id())) return; // the session is newer
            PlayerRecord after = checked(player.id(), change.apply(player));
            if (after != player) changed.add(after);
        });
        for (UUID id : sessions.keySet()) {
            sessions.computeIfPresent(id, (key, current) -> {
                PlayerRecord after = checked(key, change.apply(current));
                if (after != current) changed.add(after);
                return after;
            });
        }
        repository.saveAll(changed);
        return List.copyOf(changed);
    }

    public CompletableFuture<List<String>> names() {
        return submit(repository::names);
    }

    public CompletableFuture<List<PlayerRecord>> eliminated() {
        return submit(repository::eliminated);
    }

    /** Revives every eligible player, online or offline. */
    public CompletableFuture<ReviveAllResult> reviveAll(RevivePolicy policy) {
        return submit(() -> {
            repository.saveAll(sessions.values());
            int revived = repository.reviveAll(policy);
            List<PlayerRecord> revivedSessions = new ArrayList<>();
            for (UUID id : sessions.keySet()) {
                sessions.computeIfPresent(id, (key, current) -> {
                    PlayerRecord after = policy.apply(current);
                    if (after != current) revivedSessions.add(after);
                    return after;
                });
            }
            repository.saveAll(sessions.values());
            return new ReviveAllResult(revived, List.copyOf(revivedSessions));
        });
    }

    /**
     * Deletes all stored data. Online players can't be deleted while they play, so their sessions
     * are replaced with {@code resetOnline} applied to them and stored again.
     *
     * @return the reset sessions, so the caller can apply them in-game
     */
    public CompletableFuture<List<PlayerRecord>> deleteAll(UnaryOperator<PlayerRecord> resetOnline) {
        return submit(() -> {
            repository.deleteAll();
            sessions.replaceAll((id, current) -> checked(id, resetOnline.apply(current)));
            List<PlayerRecord> reset = List.copyOf(sessions.values());
            repository.saveAll(reset);
            return reset;
        });
    }

    /**
     * Writes every player to a CSV file in the v2 export format.
     *
     * @return number of players written
     */
    public CompletableFuture<Integer> exportCsv(Path file) {
        return submit(() -> {
            repository.saveAll(sessions.values());
            int[] count = {0};
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                repository.forEach(record -> {
                    try {
                        PlayerCsv.write(writer, record);
                        count[0]++;
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
            }
            return count[0];
        });
    }

    /**
     * Imports a CSV export (v2 or v3), overwriting existing players with the same UUID. Online
     * players' sessions are replaced with the imported data. Invalid lines are skipped and reported.
     */
    public CompletableFuture<ImportResult> importCsv(Path file) {
        return submit(() -> {
            PlayerCsv.ParseResult parsed;
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                parsed = PlayerCsv.readAll(reader);
            }
            repository.saveAll(parsed.records());
            for (PlayerRecord record : parsed.records()) sessions.replace(record.id(), record);
            return new ImportResult(parsed.records().size(), parsed.errors());
        });
    }

    /** Writes all sessions now. */
    public CompletableFuture<Void> flush() {
        return submit(() -> {
            repository.saveAll(sessions.values());
            return null;
        });
    }

    /**
     * Writes all pending changes and stops the storage thread.
     */
    @Override
    public void close() {
        try {
            flush();
        } catch (RuntimeException ignored) {
            // already closed
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                logger.severe("Timed out writing player data on shutdown; recent changes may be lost.");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }

    private void scheduleFlush(UUID id) {
        if (!pendingFlush.add(id)) return; // a queued flush will pick up this change
        try {
            executor.execute(() -> flushOne(id));
        } catch (RejectedExecutionException e) {
            pendingFlush.remove(id);
            logger.warning("Player data changed after storage was closed: " + id);
        }
    }

    private void flushOne(UUID id) {
        pendingFlush.remove(id); // before reading, so a concurrent update schedules another flush
        PlayerRecord record = sessions.get(id);
        if (record == null) return; // closeSession already saved it
        try {
            repository.save(record);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "Failed to save player data for " + id, e);
        }
    }

    private <T> CompletableFuture<T> submit(Callable<T> task) {
        CompletableFuture<T> future = new CompletableFuture<>();
        try {
            executor.execute(() -> {
                try {
                    future.complete(task.call());
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                }
            });
        } catch (RejectedExecutionException e) {
            future.completeExceptionally(new StorageException("Storage is closed"));
        }
        return future;
    }

    private static PlayerRecord checked(UUID id, PlayerRecord changed) {
        if (changed == null || !changed.id().equals(id)) {
            throw new IllegalArgumentException("A change must return a record for the same player");
        }
        return changed;
    }
}
