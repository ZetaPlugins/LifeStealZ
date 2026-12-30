package com.zetaplugins.lifestealz.plugin.death;

import com.zetaplugins.lifestealz.core.death.DeathEffect.HeartItemKind;
import com.zetaplugins.zetacore.di.annotation.Service;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;

@Service
public final class HeartItems {
    private final NamespacedKey kindKey;

    public HeartItems(JavaPlugin plugin) {
        this.kindKey = new NamespacedKey(plugin, "heart");
    }

    public ItemStack create(HeartItemKind kind) {
        ItemStack item = new ItemStack(Material.RED_DYE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Heart", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, kind.name().toLowerCase(Locale.ROOT));
        item.setItemMeta(meta);
        return item;
    }
}
