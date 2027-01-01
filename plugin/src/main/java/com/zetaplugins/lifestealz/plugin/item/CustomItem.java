package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.core.item.HeartUse;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.permissions.Permissible;

import java.util.List;
import java.util.Optional;

/**
 * One item from items.yml.
 *
 * @param texture item model used while the resource pack is on; empty for the normal look
 * @param heart  only meaningful for {@link ItemType#HEART}
 * @param beacon only meaningful for {@link ItemType#REVIVE_BEACON}
 * @param worlds names of the worlds the item can be used in; empty means all
 */
public record CustomItem(
        String id,
        String name,
        List<String> lore,
        Material material,
        boolean enchanted,
        int customModelId,
        Optional<NamespacedKey> texture,
        ItemType type,
        HeartUse heart,
        Beacon beacon,
        boolean requirePermission,
        boolean craftable,
        List<Recipe> recipes,
        boolean invulnerable,
        boolean despawnable,
        List<String> worlds,
        Optional<UseSound> sound
) {
    /** @param slots nine raw ingredients, row by row; see {@code Ingredient} */
    public record Recipe(String id, List<String> slots) {}

    /** @param sound key or enum style name */
    public record UseSound(String sound, float volume, float pitch) {}

    /** @param decoy block shown around the beacon; AIR for none */
    public record Beacon(
            int reviveSeconds,
            boolean breakableWhileReviving,
            Material decoy,
            boolean enchantParticles,
            boolean laser,
            Material innerLaser,
            Material outerLaser,
            boolean particleRing,
            ParticleColor particleColor
    ) {}

    public boolean isAllowedIn(String world) {
        return worlds.isEmpty() || worlds.contains(world);
    }

    public boolean isAllowedFor(Permissible user) {
        return !requirePermission
                || user.hasPermission("lifestealz.item." + id)
                || user.hasPermission("lifestealz.item.*");
    }
}
