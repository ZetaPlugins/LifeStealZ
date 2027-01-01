package com.zetaplugins.lifestealz.plugin;

import com.zetaplugins.lifestealz.plugin.item.menu.MenuListener;
import com.zetaplugins.lifestealz.plugin.migration.V2Migration;
import com.zetaplugins.lifestealz.plugin.region.Regions;
import com.zetaplugins.zetacore.ZetaCorePlugin;
import com.zetaplugins.zetacore.annotation.ZetaPlugin;

@ZetaPlugin(packagePrefix = "com.zetaplugins.lifestealz.plugin", commandNamespace = "lifestealz", bstatsId = 18735)
public final class LifeStealZ extends ZetaCorePlugin {
    // In the constructor, because Bukkit still enables a plugin whose onLoad has failed.
    public LifeStealZ() {
        if (!isPaper()) {
            getLogger().severe("LifeStealZ does not work on Spigot or CraftBukkit. It needs Paper or a fork of Paper, "
                    + "such as Purpur. You can usually swap the server jar and keep your worlds, plugins and configs: "
                    + "https://papermc.io/downloads/paper");
            throw new IllegalStateException("LifeStealZ needs Paper, but this server is not running it");
        }
    }

    @Override
    public void onLoad() {
        Regions.registerFlags(getLogger());
        V2Migration.run(this);
    }

    @Override
    protected void onShutdown() {
        MenuListener.closeAll();
    }

    private static boolean isPaper() {
        try {
            Class.forName("io.papermc.paper.ServerBuildInfo", false, LifeStealZ.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
