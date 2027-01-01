package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.zetacore.permission.Permission;
import com.zetaplugins.zetacore.permission.PermissionHolder;
import org.bukkit.permissions.PermissionDefault;

/** Permissions of the commands, registered by ZetaCore. */
@PermissionHolder
public final class Permissions {
    private Permissions() {}

    public static final Permission ELIMINATE = op("lifestealz.admin.eliminate", "Eliminate a player");
    public static final Permission REVIVE = op("lifestealz.admin.revive", "Revive a player");
    public static final Permission BYPASS_REVIVE_LIMIT = op("lifestealz.bypassrevivelimit", "Revive players beyond the revive limit");
    public static final Permission SET_HEARTS = op("lifestealz.admin.setlife", "Change a player's hearts");
    public static final Permission RELOAD = op("lifestealz.admin.reload", "Reload the plugin");
    public static final Permission GRACE_PERIOD = op("lifestealz.admin.graceperiod", "Manage players' grace periods and the global one");
    public static final Permission CHECK_BYPASS = op("lifestealz.admin.bypasscheck", "Check a player's bypass status");
    public static final Permission MANAGE_DATA = op("lifestealz.managedata", "Import and export player data");
    public static final Permission DEBUG = op("lifestealz.admin.debug", "Generate and upload debug reports");
    public static final Permission GIVE_ITEM = op("lifestealz.admin.giveitem", "Give custom items to players");
    public static final Permission USE_REVIVE = new Permission("lifestealz.revive", PermissionDefault.TRUE, "Revive players with a revive item or beacon");
    public static final Permission WITHDRAW = new Permission("lifestealz.withdraw", PermissionDefault.TRUE, "Turn your own hearts into items");
    public static final Permission VIEW_RECIPES = new Permission("lifestealz.viewrecipes", PermissionDefault.TRUE, "View the recipes of custom items");
    public static final Permission HELP = new Permission("lifestealz.help", PermissionDefault.TRUE, "See the help page");
    public static final Permission VIEW_HEARTS = new Permission("lifestealz.viewhearts", PermissionDefault.TRUE, "View your own hearts");

    private static Permission op(String value, String description) {
        return new Permission(value, PermissionDefault.OP, description);
    }
}
