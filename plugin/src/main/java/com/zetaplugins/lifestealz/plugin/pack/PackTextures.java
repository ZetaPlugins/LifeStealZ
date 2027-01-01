package com.zetaplugins.lifestealz.plugin.pack;

import com.zetaplugins.lifestealz.plugin.item.ItemType;
import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The item models of the official resource pack (the {@code resourcepack} folder of the repository). */
public final class PackTextures {
    public static final String NONE = "none";
    public static final List<String> HEARTS = List.of(
            "heart", "hardcore_heart", "golden_heart", "poisoned_heart", "withered_heart", "frozen_heart",
            "crystal_heart", "broken_heart", "soul_heart", "shiny_golden_heart");
    public static final List<String> REVIVES = List.of("revive_crystal", "revive_ankh", "revive_feather");
    public static final List<String> REVIVE_BEACONS = List.of(
            "revive_beacon", "revive_beacon_arrow", "revive_beacon_phoenix", "revive_beacon_skull", "revive_beacon_hourglass");

    private static final String NAMESPACE = "lifestealz";

    private PackTextures() {}

    /** The textures of the official pack that items of this type can have. */
    public static List<String> namesFor(ItemType type) {
        return switch (type) {
            case HEART -> HEARTS;
            case REVIVE_BEACON -> REVIVE_BEACONS;
            case REVIVE -> REVIVES;
            case NONE, NON_USABLE -> List.of();
        };
    }

    /** The model to put over a placed beacon. Ours only cover its core, those of other packs all of it. */
    public static NamespacedKey placed(NamespacedKey texture) {
        return texture.getNamespace().equals(NAMESPACE) ? new NamespacedKey(NAMESPACE, "placed/" + texture.getKey()) : texture;
    }

    /**
     * @param raw a name from the official pack, the {@code namespace:path} of another pack's item model, or "none"
     * @return the item model, or empty for the item's normal look
     * @throws IllegalArgumentException if it is none of these, or not meant for this type of item
     */
    public static Optional<NamespacedKey> parse(String raw, ItemType type) {
        if (raw.isBlank() || raw.equalsIgnoreCase(NONE)) return Optional.empty();
        NamespacedKey key = NamespacedKey.fromString(raw.contains(":") ? raw : NAMESPACE + ":" + raw);
        if (key == null) throw new IllegalArgumentException("'" + raw + "' is not a valid texture");
        if (!key.getNamespace().equals(NAMESPACE) || namesFor(type).contains(key.getKey())) return Optional.of(key);

        boolean exists = HEARTS.contains(key.getKey()) || REVIVES.contains(key.getKey()) || REVIVE_BEACONS.contains(key.getKey());
        List<String> options = new ArrayList<>(List.of(NONE));
        options.addAll(namesFor(type));
        throw new IllegalArgumentException((exists
                ? "'" + raw + "' can't be used for items of type \"" + type.id() + "\""
                : "unknown texture '" + raw + "'")
                + ". Use one of: " + String.join(", ", options) + ", or namespace:name for one from another resource pack");
    }
}
