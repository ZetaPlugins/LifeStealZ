package com.zetaplugins.lifestealz.plugin.death;

import com.zetaplugins.lifestealz.core.death.DeathEffect.HeartItemKind;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.inventory.ItemStack;

/** The configured heart item for each kind of drop. */
@Service
public final class HeartItems {
    private final SettingsService settings;
    private final ItemStacks stacks;

    public HeartItems(SettingsService settings, ItemStacks stacks) {
        this.settings = settings;
        this.stacks = stacks;
    }

    public ItemStack create(HeartItemKind kind) {
        return stacks.create(settings.get().items().droppedHearts().get(kind));
    }
}
