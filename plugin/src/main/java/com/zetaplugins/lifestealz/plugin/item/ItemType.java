package com.zetaplugins.lifestealz.plugin.item;

import java.util.Arrays;
import java.util.Optional;

public enum ItemType {
    /** Gives hearts when used. */
    HEART("heart"),
    /** Revives an eliminated player instantly when used. */
    REVIVE("revive"),
    /** Is placed as a block that revives an eliminated player after some time. */
    REVIVE_BEACON("revivebeacon"),
    /** Behaves like its material. */
    NONE("none"),
    /** Can only be used for crafting. */
    NON_USABLE("non-usable");

    private final String id;

    ItemType(String id) {
        this.id = id;
    }

    /** The name in items.yml, also stored on the item itself. */
    public String id() {
        return id;
    }

    public static Optional<ItemType> fromId(String id) {
        return Arrays.stream(values()).filter(type -> type.id.equalsIgnoreCase(id)).findFirst();
    }
}
