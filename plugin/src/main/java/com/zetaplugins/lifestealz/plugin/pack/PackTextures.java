package com.zetaplugins.lifestealz.plugin.pack;

import org.bukkit.NamespacedKey;

import java.util.List;
import java.util.Optional;

/** The item models of the official resource pack (the {@code resourcepack} folder of the repository). */
public final class PackTextures {
    public static final String NONE = "none";
    public static final List<String> NAMES = List.of(
            "heart", "hardcore_heart", "golden_heart", "poisoned_heart", "withered_heart", "frozen_heart",
            "crystal_heart", "broken_heart", "soul_heart", "shiny_golden_heart",
            "revive_beacon", "revive_beacon_arrow", "revive_beacon_phoenix", "revive_beacon_skull", "revive_beacon_hourglass");

    private PackTextures() {}

    /**
     * @param raw a name from the official pack, the {@code namespace:path} of another pack's item model, or "none"
     * @return the item model, or empty for the item's normal look
     * @throws IllegalArgumentException if it is none of these
     */
    public static Optional<NamespacedKey> parse(String raw) {
        if (raw.isBlank() || raw.equalsIgnoreCase(NONE)) return Optional.empty();
        if (raw.contains(":")) {
            NamespacedKey key = NamespacedKey.fromString(raw);
            if (key == null) throw new IllegalArgumentException("'" + raw + "' is not a valid item model key");
            return Optional.of(key);
        }
        if (!NAMES.contains(raw)) {
            throw new IllegalArgumentException("unknown texture '" + raw + "'. Use one of: " + NONE + ", " + String.join(", ", NAMES));
        }
        return Optional.of(new NamespacedKey("lifestealz", raw));
    }
}
