package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.di.annotation.Service;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Optional;

/**
 * Turns items from items.yml into item stacks and recognizes them again. The tags are the same as in v2, so that
 * items from before an update keep working. So is the look, except for the item model; see {@link ItemModels}.
 */
@Service
public final class ItemStacks {
    private final SettingsService settings;
    private final Messages messages;
    private final NamespacedKey idKey;
    private final NamespacedKey typeKey;
    private final NamespacedKey heartValueKey;
    private final NamespacedKey despawnableKey;
    private final NamespacedKey invulnerableKey;

    public ItemStacks(JavaPlugin plugin, SettingsService settings, Messages messages) {
        this.settings = settings;
        this.messages = messages;
        this.idKey = new NamespacedKey(plugin, "customitemid");
        this.typeKey = new NamespacedKey(plugin, "customitemtype");
        this.heartValueKey = new NamespacedKey(plugin, "customheartvalue");
        this.despawnableKey = new NamespacedKey(plugin, "despawnable");
        this.invulnerableKey = new NamespacedKey(plugin, "invulnerable");
    }

    public ItemStack create(CustomItem item) {
        ItemStack stack = new ItemStack(item.material());
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(messages.format(item.name()));
        meta.lore(item.lore().stream().map(messages::format).toList());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (item.enchanted()) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        }
        setModel(meta, item.id(), item.customModelId());
        applyTexture(meta, item);

        PersistentDataContainer data = meta.getPersistentDataContainer();
        data.set(idKey, PersistentDataType.STRING, item.id());
        data.set(typeKey, PersistentDataType.STRING, item.type().id());
        data.set(despawnableKey, PersistentDataType.BOOLEAN, item.despawnable());
        data.set(invulnerableKey, PersistentDataType.BOOLEAN, item.invulnerable());
        if (item.type() == ItemType.HEART) {
            data.set(heartValueKey, PersistentDataType.INTEGER, item.heart().value().hearts());
        }
        stack.setItemMeta(meta);
        return stack;
    }

    /** The item model to use right now, or null for the one of the material. */
    public NamespacedKey model(CustomItem item) {
        return settings.get().resourcePack().isPresent() ? item.texture().orElse(null) : null;
    }

    /**
     * Gives one of our items the texture from the current settings.
     * @return whether the stack was changed
     */
    public boolean updateModel(ItemStack stack) {
        if (!isCustom(stack)) return false;
        ItemMeta before = stack.getItemMeta();
        ItemMeta meta = before.clone();
        applyTexture(meta, find(stack).orElse(null));
        if (meta.equals(before)) return false;
        stack.setItemMeta(meta);
        return true;
    }

    /** @param item null if it has been removed from items.yml */
    private void applyTexture(ItemMeta meta, CustomItem item) {
        NamespacedKey model = item == null ? null : model(item);
        meta.setItemModel(model);
        // Nether stars glint even without enchantments, which would tint the texture.
        meta.setEnchantmentGlintOverride(model != null && !item.enchanted() ? false : null);
    }

    /** Lets resource packs select a model by {@code lifestealz_<name>}, or by the number if it isn't 0. */
    public static void setModel(ItemMeta meta, String name, int number) {
        CustomModelDataComponent model = meta.getCustomModelDataComponent();
        model.setStrings(List.of("lifestealz_" + name));
        if (number != 0) model.setFloats(List.of((float) number));
        meta.setCustomModelDataComponent(model);
    }

    /** Whether this is one of our items, even if it has been removed from items.yml since. */
    public boolean isCustom(ItemStack stack) {
        return id(stack).isPresent();
    }

    /** The current definition of a stack's item; empty for other items and for ones removed from items.yml. */
    public Optional<CustomItem> find(ItemStack stack) {
        return id(stack).flatMap(settings.get().items().catalog()::find);
    }

    /** The hearts a stack was created with, which outlast changes to items.yml. */
    public Health heartValue(ItemStack stack, CustomItem item) {
        Integer stored = stack.getPersistentDataContainer().get(heartValueKey, PersistentDataType.INTEGER);
        return stored == null || stored < 1 ? item.heart().value() : Health.ofHearts(stored);
    }

    public boolean isDespawnable(ItemStack stack) {
        return stack.getPersistentDataContainer().getOrDefault(despawnableKey, PersistentDataType.BOOLEAN, true);
    }

    public boolean isInvulnerable(ItemStack stack) {
        return stack.getPersistentDataContainer().getOrDefault(invulnerableKey, PersistentDataType.BOOLEAN, false);
    }

    private Optional<String> id(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        return Optional.ofNullable(stack.getPersistentDataContainer().get(idKey, PersistentDataType.STRING));
    }
}
