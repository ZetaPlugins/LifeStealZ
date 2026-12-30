package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemCatalog;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.item.menu.RecipeMenu;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandSenderMustBePlayerException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
final class RecipeSubCommand implements SubCommand {
    private final JavaPlugin plugin;
    private final SettingsService settings;
    private final ItemStacks stacks;
    private final Messages messages;

    RecipeSubCommand(JavaPlugin plugin, SettingsService settings, ItemStacks stacks, Messages messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.stacks = stacks;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "recipe";
    }

    @Override
    public Permission permission() {
        return Permissions.VIEW_RECIPES;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        Player player = ctx.getPlayerSender().orElseThrow(CommandSenderMustBePlayerException::new);
        ArgumentList args = ctx.getArgs();
        ItemCatalog catalog = settings.get().items().catalog();
        CustomItem item = catalog.findIgnoreCase(args.getString(1, "")).orElseThrow(() -> new CommandUsageException(
                "/lifestealz recipe <" + String.join(" | ", catalog.ids()) + "> [recipe]"));

        if (!item.craftable() || item.recipes().isEmpty()) {
            messages.send(player, "recipeNotCraftable", Map.of());
            return;
        }
        String recipeId = args.getArg(2);
        Optional<CustomItem.Recipe> recipe = item.recipes().stream()
                .filter(r -> recipeId == null || r.id().equalsIgnoreCase(recipeId)).findFirst();
        if (recipe.isEmpty()) {
            messages.send(player, "recipeNotFound", Map.of());
            return;
        }
        new RecipeMenu(plugin, messages, stacks, catalog, item, recipe.get()).open(player);
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        ArgumentList args = ctx.getArgs();
        ItemCatalog catalog = settings.get().items().catalog();
        return switch (args.size()) {
            case 2 -> catalog.all().stream().filter(CustomItem::craftable).map(CustomItem::id).toList();
            case 3 -> catalog.findIgnoreCase(args.getArg(1)).stream()
                    .flatMap(item -> item.recipes().stream()).map(CustomItem.Recipe::id).toList();
            default -> List.of();
        };
    }
}
