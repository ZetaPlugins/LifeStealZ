package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.ItemModels;
import com.zetaplugins.lifestealz.plugin.item.recipe.Recipes;
import com.zetaplugins.lifestealz.plugin.item.revive.ReviveBeacons;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.pack.ResourcePacks;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
final class ReloadSubCommand implements SubCommand {
    private final SettingsService settings;
    private final Messages messages;
    private final Recipes recipes;
    private final ResourcePacks packs;
    private final ItemModels models;
    private final ReviveBeacons beacons;
    private final Logger logger;

    ReloadSubCommand(SettingsService settings, Messages messages, Recipes recipes,
                     ResourcePacks packs, ItemModels models, ReviveBeacons beacons, Logger logger) {
        this.settings = settings;
        this.messages = messages;
        this.recipes = recipes;
        this.packs = packs;
        this.models = models;
        this.beacons = beacons;
        this.logger = logger;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public Permission permission() {
        return Permissions.RELOAD;
    }

    @Override
    public void execute(CommandContext ctx) {
        try {
            settings.reload();
            messages.reload();
            recipes.register();
            packs.update();
            models.updateOnline();
            beacons.updateTextures();
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "Could not reload the configuration", e);
            messages.send(ctx.getSender(), "reloadError",
                    Map.of("%error%", MiniMessage.miniMessage().escapeTags(String.valueOf(e.getMessage()))));
            return;
        }
        messages.send(ctx.getSender(), "reloadMsg", Map.of());
    }
}
