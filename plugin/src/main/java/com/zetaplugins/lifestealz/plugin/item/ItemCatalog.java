package com.zetaplugins.lifestealz.plugin.item;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** All items of items.yml, in file order. Immutable. */
public final class ItemCatalog {
    private final Map<String, CustomItem> items;

    public ItemCatalog(Collection<CustomItem> items) {
        Map<String, CustomItem> byId = new LinkedHashMap<>();
        for (CustomItem item : items) byId.put(item.id(), item);
        this.items = Collections.unmodifiableMap(byId);
    }

    public Optional<CustomItem> find(String id) {
        return Optional.ofNullable(items.get(id));
    }

    public Optional<CustomItem> findIgnoreCase(String id) {
        return items.values().stream().filter(item -> item.id().equalsIgnoreCase(id)).findFirst();
    }

    public Set<String> ids() {
        return items.keySet();
    }

    public Collection<CustomItem> all() {
        return items.values();
    }
}
