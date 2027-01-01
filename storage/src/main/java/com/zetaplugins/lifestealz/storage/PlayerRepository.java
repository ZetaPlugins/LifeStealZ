package com.zetaplugins.lifestealz.storage;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.player.RevivePolicy;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Blocking access to stored player data. Every method may do I/O, so it must never be called on
 * the server thread; use {@link PlayerStore}, which runs these on its own thread.
 *
 * <p>Throws {@link StorageException} from any method if the database fails
 */
public interface PlayerRepository {

    Optional<PlayerRecord> find(UUID id);

    /**
     * Case-insensitive lookup by last known name. Several players can have the same one: someone who
     * changed their name keeps the old one here until they join again, even if it was taken by another player.
     */
    List<PlayerRecord> findByName(String name);

    /** Insert or fully overwrite. */
    void save(PlayerRecord record);

    /** Insert or fully overwrite, atomically. */
    void saveAll(Collection<PlayerRecord> records);

    List<String> names();

    List<PlayerRecord> eliminated();

    /**
     * Revive every stored player the policy allows.
     *
     * @return number of revived players
     */
    int reviveAll(RevivePolicy policy);

    void forEach(Consumer<PlayerRecord> action);

    int count();

    void deleteAll();
}
