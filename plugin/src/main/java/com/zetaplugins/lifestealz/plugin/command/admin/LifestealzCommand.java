package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.command.BaseCommand;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.annotation.Alias;
import com.zetaplugins.zetacore.command.annotation.Command;
import com.zetaplugins.zetacore.command.annotation.Description;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandPermissionException;
import com.zetaplugins.zetacore.permission.Permission;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Command("lifestealz")
@Alias("lsz")
@Description("LifeStealZ help and admin commands")
public final class LifestealzCommand extends BaseCommand {
    private static final String HELP = "help";

    private record HelpEntry(String command, Permission permission, String description) {}

    private static final List<HelpEntry> HELP_ENTRIES = List.of(
            new HelpEntry("/lifestealz reload", Permissions.RELOAD, "reload the config, items and language files"),
            new HelpEntry("/lifestealz hearts", Permissions.SET_HEARTS, "view or change a player's hearts"),
            new HelpEntry("/lifestealz giveitem", Permissions.GIVE_ITEM, "give custom items, such as hearts"),
            new HelpEntry("/lifestealz recipe", Permissions.VIEW_RECIPES, "view the recipes of custom items"),
            new HelpEntry("/lifestealz graceperiod", Permissions.GRACE_PERIOD, "manage players' grace periods and the global one"),
            new HelpEntry("/lifestealz checkbypass", Permissions.CHECK_BYPASS, "check a player's bypass status"),
            new HelpEntry("/lifestealz data", Permissions.MANAGE_DATA, "import or export player data"),
            new HelpEntry("/lifestealz debug", Permissions.DEBUG, "generate or upload a debug report"),
            new HelpEntry("/lifestealz revive", Permissions.REVIVE, "revive an eliminated player"),
            new HelpEntry("/lifestealz eliminate", Permissions.ELIMINATE, "eliminate a player"),
            new HelpEntry("/hearts", Permissions.VIEW_HEARTS, "view your hearts"));

    private final CommandSupport support;
    private final Map<String, SubCommand> subCommands = new LinkedHashMap<>();

    public LifestealzCommand(JavaPlugin plugin, CommandSupport support, ReloadSubCommand reload, HeartsSubCommand hearts,
                             ReviveSubCommand revive, EliminateSubCommand eliminate,
                             GiveItemSubCommand giveItem, RecipeSubCommand recipe,
                             GracePeriodSubCommand gracePeriod, CheckBypassSubCommand checkBypass, DataSubCommand data,
                             DebugSubCommand debug) {
        super(plugin, support, null);
        this.support = support;
        for (SubCommand subCommand : List.of(reload, hearts, revive, eliminate, giveItem, recipe, gracePeriod, checkBypass, data, debug)) {
            subCommands.put(subCommand.name(), subCommand);
        }
    }

    @Override
    protected void run(CommandContext ctx) throws CommandException {
        String name = ctx.getArgs().getString(0, "").toLowerCase(Locale.ROOT);
        if (name.equals(HELP)) {
            requirePermission(ctx, Permissions.HELP);
            sendHelp(ctx.getSender());
            return;
        }
        SubCommand subCommand = subCommands.get(name);
        if (subCommand == null) {
            support.messages().send(ctx.getSender(), "newVersionMsg",
                    Map.of("%version%", getPlugin().getPluginMeta().getVersion()));
            return;
        }
        requirePermission(ctx, subCommand.permission());
        subCommand.execute(ctx);
    }

    @Override
    protected List<String> complete(CommandContext ctx) {
        ArgumentList args = ctx.getArgs();
        CommandSender sender = ctx.getSender();
        if (args.size() == 1) {
            List<String> options = new ArrayList<>();
            if (Permissions.HELP.has(sender)) options.add(HELP);
            subCommands.values().stream().filter(c -> c.permission().has(sender)).map(SubCommand::name).forEach(options::add);
            return getDisplayOptions(options, args.getCurrentArg());
        }
        SubCommand subCommand = subCommands.get(args.getString(0, "").toLowerCase(Locale.ROOT));
        if (subCommand == null || !subCommand.permission().has(sender)) return List.of();
        return getDisplayOptions(subCommand.complete(ctx), args.getCurrentArg());
    }

    private static void requirePermission(CommandContext ctx, Permission permission) throws CommandPermissionException {
        if (!permission.has(ctx.getSender())) throw new CommandPermissionException(permission);
    }

    private static void sendHelp(CommandSender sender) {
        TextComponent.Builder help = Component.text().append(Component.text("LifeStealZ", NamedTextColor.RED))
                .append(Component.text(" help", NamedTextColor.GRAY));
        for (HelpEntry entry : HELP_ENTRIES) {
            if (!entry.permission().has(sender)) continue;
            help.appendNewline()
                    .append(Component.text(entry.command(), NamedTextColor.RED)
                            .clickEvent(ClickEvent.suggestCommand(entry.command())))
                    .append(Component.text(" - " + entry.description(), NamedTextColor.GRAY));
        }
        sender.sendMessage(help.build());
    }
}
