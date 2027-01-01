package com.zetaplugins.lifestealz.plugin.region;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import org.bukkit.entity.Player;

/** The WorldGuard flag "heartloss". Only use this class if WorldGuard is installed. */
final class HeartLossFlag {
    private static final String NAME = "heartloss";

    private static StateFlag flag;

    private HeartLossFlag() {}

    /** @throws IllegalStateException if WorldGuard is already enabled or the name is taken by a different kind of flag */
    static void register() {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        StateFlag created = new StateFlag(NAME, true);
        try {
            registry.register(created);
            flag = created;
        } catch (FlagConflictException e) {
            Flag<?> existing = registry.get(NAME);
            if (!(existing instanceof StateFlag state)) {
                throw new IllegalStateException("another plugin uses the flag \"" + NAME + "\"", e);
            }
            flag = state;
        }
    }

    /** Allowed unless a region at the player's location denies it. */
    static boolean allows(Player player) {
        if (flag == null) return true; // could not be registered
        return WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery()
                .testState(BukkitAdapter.adapt(player.getLocation()), WorldGuardPlugin.inst().wrapPlayer(player), flag);
    }
}
