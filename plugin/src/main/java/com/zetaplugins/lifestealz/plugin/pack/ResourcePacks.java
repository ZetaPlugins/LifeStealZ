package com.zetaplugins.lifestealz.plugin.pack;

import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.di.annotation.PostConstruct;
import com.zetaplugins.zetacore.di.annotation.Service;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Sends our resource pack in addition to those of the server and other plugins. */
@Service(eagerlyLoad = true)
public final class ResourcePacks {
    private static final UUID ID = UUID.nameUUIDFromBytes("lifestealz:resourcepack".getBytes(StandardCharsets.UTF_8));

    private final SettingsService settings;
    private final Messages messages;
    /** What players online have been sent, or null if the pack is off. */
    private PackSettings sent;
    private final Set<UUID> loaded = new HashSet<>();

    public ResourcePacks(SettingsService settings, Messages messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @PostConstruct
    void init() {
        sent = settings.get().resourcePack().orElse(null);
    }

    public void send(Player player) {
        settings.get().resourcePack().ifPresent(pack -> {
            ResourcePackRequest.Builder request = ResourcePackRequest.resourcePackRequest()
                    .packs(ResourcePackInfo.resourcePackInfo(ID, pack.url(), pack.sha1()))
                    .replace(false)
                    .required(pack.force());
            if (!pack.prompt().isBlank()) request.prompt(messages.format(pack.prompt()));
            player.sendResourcePacks(request.build());
        });
    }

    /** Whether the player can see our textures right now. */
    public boolean isLoaded(Player player) {
        return loaded.contains(player.getUniqueId());
    }

    /** @return whether this was about our pack */
    boolean onStatus(PlayerResourcePackStatusEvent event) {
        if (!event.getID().equals(ID)) return false;
        switch (event.getStatus()) {
            case SUCCESSFULLY_LOADED -> loaded.add(event.getPlayer().getUniqueId());
            case ACCEPTED, DOWNLOADED -> { } // on the way
            default -> loaded.remove(event.getPlayer().getUniqueId());
        }
        return true;
    }

    void forget(Player player) {
        loaded.remove(player.getUniqueId());
    }

    /** Applies changed settings to everyone online. */
    public void update() {
        PackSettings current = settings.get().resourcePack().orElse(null);
        if (Objects.equals(current, sent)) return;
        sent = current;
        if (current == null) loaded.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (current != null) send(player);
            else player.removeResourcePacks(ID);
        }
    }
}
