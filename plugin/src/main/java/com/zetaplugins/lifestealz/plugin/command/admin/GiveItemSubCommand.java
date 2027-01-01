package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.command.PlayerEditor;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.Inventories;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
final class GiveItemSubCommand implements SubCommand {
    private static final String SILENT = "silent";
    /** 100 stacks, like the vanilla give command. */
    private static final int MAX_AMOUNT = 6400;

    private final SettingsService settings;
    private final ItemStacks stacks;
    private final Messages messages;

    GiveItemSubCommand(SettingsService settings, ItemStacks stacks, Messages messages) {
        this.settings = settings;
        this.stacks = stacks;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "giveitem";
    }

    @Override
    public Permission permission() {
        return Permissions.GIVE_ITEM;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        ArgumentList args = ctx.getArgs();
        Optional<CustomItem> item = settings.get().items().catalog().findIgnoreCase(args.getString(2, ""));
        int amount = args.hasArg(3) ? args.getInt(3, -1) : 1;
        if (item.isEmpty() || amount < 1 || amount > MAX_AMOUNT) {
            throw new CommandUsageException("/lifestealz giveitem <player | +> <"
                    + String.join(" | ", settings.get().items().catalog().ids()) + "> [amount] [" + SILENT + "]");
        }

        List<Player> targets = PlayerEditor.ONLINE.equals(args.getArg(1))
                ? List.copyOf(Bukkit.getOnlinePlayers())
                : ctx.getPlayer(1).map(List::of).orElse(List.of());
        if (targets.isEmpty()) {
            messages.send(ctx.getSender(), "playerNotFound", Map.of());
            return;
        }

        boolean silent = SILENT.equalsIgnoreCase(args.getArg(4));
        for (Player target : targets) {
            Inventories.give(target, stacks.create(item.get()), amount);
            if (!silent) messages.send(target, "giveItem", Map.of("%amount%", amount, "%item%", item.get().name()));
            if (target != ctx.getSender()) {
                messages.send(ctx.getSender(), "giveItemSuccess",
                        Map.of("%amount%", amount, "%item%", item.get().name(), "%player%", target.getName()));
            }
        }
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        return switch (ctx.getArgs().size()) {
            case 2 -> {
                List<String> options = new ArrayList<>(List.of(PlayerEditor.ONLINE));
                Bukkit.getOnlinePlayers().forEach(player -> options.add(player.getName()));
                yield options;
            }
            case 3 -> List.copyOf(settings.get().items().catalog().ids());
            case 4 -> List.of("1", "32", "64");
            case 5 -> List.of(SILENT);
            default -> List.of();
        };
    }
}
