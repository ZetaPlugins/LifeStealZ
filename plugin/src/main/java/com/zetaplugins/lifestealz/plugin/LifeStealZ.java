package com.zetaplugins.lifestealz.plugin;

import com.zetaplugins.lifestealz.plugin.item.menu.MenuListener;
import com.zetaplugins.zetacore.ZetaCorePlugin;
import com.zetaplugins.zetacore.annotation.ZetaPlugin;

@ZetaPlugin(packagePrefix = "com.zetaplugins.lifestealz.plugin", commandNamespace = "lifestealz")
public final class LifeStealZ extends ZetaCorePlugin {
    @Override
    protected void onShutdown() {
        MenuListener.closeAll();
    }
}
