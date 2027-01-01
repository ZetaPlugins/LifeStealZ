package com.zetaplugins.lifestealz.plugin;

import com.zetaplugins.lifestealz.plugin.item.menu.MenuListener;
import com.zetaplugins.lifestealz.plugin.migration.V2Migration;
import com.zetaplugins.lifestealz.plugin.region.Regions;
import com.zetaplugins.zetacore.ZetaCorePlugin;
import com.zetaplugins.zetacore.annotation.ZetaPlugin;

@ZetaPlugin(packagePrefix = "com.zetaplugins.lifestealz.plugin", commandNamespace = "lifestealz", bstatsId = 18735)
public final class LifeStealZ extends ZetaCorePlugin {
    @Override
    public void onLoad() {
        Regions.registerFlags(getLogger());
        V2Migration.run(this);
    }

    @Override
    protected void onShutdown() {
        MenuListener.closeAll();
    }
}
