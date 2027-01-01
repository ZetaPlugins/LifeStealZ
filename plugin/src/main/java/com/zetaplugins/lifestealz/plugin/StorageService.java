package com.zetaplugins.lifestealz.plugin;

import com.zetaplugins.lifestealz.plugin.config.SettingsMapper;
import com.zetaplugins.lifestealz.plugin.config.StorageConfig;
import com.zetaplugins.lifestealz.storage.PlayerStore;
import com.zetaplugins.lifestealz.storage.Storage;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.PreDestroy;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.plugin.java.JavaPlugin;

@Service(eagerlyLoad = true)
public final class StorageService {
    private final JavaPlugin plugin;
    private final StorageConfig config;
    private Storage storage;

    public StorageService(JavaPlugin plugin, StorageConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    @PostConstruct
    void open() {
        storage = Storage.open(SettingsMapper.toStorage(config, plugin.getDataFolder().toPath()), plugin.getLogger());
    }

    @PreDestroy
    void close() {
        if (storage != null) storage.close();
    }

    public PlayerStore players() {
        return storage.players();
    }
}
