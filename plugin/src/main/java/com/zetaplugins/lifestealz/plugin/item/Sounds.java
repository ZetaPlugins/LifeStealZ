package com.zetaplugins.lifestealz.plugin.item;

import org.bukkit.Registry;
import org.bukkit.Sound;

import java.util.Locale;
import java.util.Optional;

public final class Sounds {
    private Sounds() {}

    /** @param name a key such as {@code entity.player.levelup}, or the v2 style {@code ENTITY_PLAYER_LEVELUP} */
    public static Optional<Sound> find(String name) {
        String wanted = normalize(name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name);
        return Registry.SOUNDS.stream()
                .filter(sound -> normalize(Registry.SOUNDS.getKeyOrThrow(sound).getKey()).equals(wanted))
                .findFirst();
    }

    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT).replace('.', '_');
    }
}
