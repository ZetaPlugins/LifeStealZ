package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.zetacore.command.CommandUtils;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Names of stored players for tab completion. Completing can't wait for the database, so it uses the
 * last known names and refreshes them in the background when they are getting old.
 */
@Service
public final class StoredNames {
    private static final long MAX_AGE_NANOS = TimeUnit.SECONDS.toNanos(5);

    private final StorageService storage;
    private final AtomicLong refreshedAt = new AtomicLong();
    private volatile List<String> all = List.of();
    private volatile List<String> eliminated = List.of();

    public StoredNames(StorageService storage) {
        this.storage = storage;
    }

    @PostConstruct
    void refresh() {
        refreshedAt.set(System.nanoTime());
        storage.players().names().thenAccept(names -> all = List.copyOf(names));
        storage.players().eliminated().thenAccept(records ->
                eliminated = records.stream().map(PlayerRecord::name).toList());
    }

    /** @param selectors offered in addition to the names, e.g. {@link PlayerEditor#EVERYONE} */
    public List<String> complete(String input, String... selectors) {
        refreshIfOld();
        return complete(all, input, selectors);
    }

    public List<String> completeEliminated(String input, String... selectors) {
        refreshIfOld();
        return complete(eliminated, input, selectors);
    }

    private static List<String> complete(List<String> names, String input, String... selectors) {
        List<String> options = new ArrayList<>(List.of(selectors));
        names.stream().distinct().forEach(options::add);
        return CommandUtils.getDisplayOptions(options, input);
    }

    private void refreshIfOld() {
        long last = refreshedAt.get();
        if (System.nanoTime() - last > MAX_AGE_NANOS && refreshedAt.compareAndSet(last, System.nanoTime())) refresh();
    }
}
