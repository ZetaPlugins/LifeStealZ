package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.annotation.Command;
import com.zetaplugins.zetacore.command.annotation.Description;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandSenderMustBePlayerException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;

@Command("hearts")
@Description("View your hearts")
public final class HeartsCommand extends BaseCommand {
    private final CommandSupport support;
    private final StorageService storage;

    public HeartsCommand(JavaPlugin plugin, CommandSupport support, StorageService storage) {
        super(plugin, support, Permissions.VIEW_HEARTS);
        this.support = support;
        this.storage = storage;
    }

    @Override
    protected void run(CommandContext ctx) throws CommandException {
        Player player = ctx.getPlayerSender().orElseThrow(CommandSenderMustBePlayerException::new);
        if (ctx.getArgs().hasArg(0)) throw new CommandUsageException("/hearts");
        storage.players().session(player.getUniqueId()).ifPresent(record ->
                support.messages().send(player, "viewheartsYou", Map.of("%amount%", record.maxHealth().hearts())));
    }

    @Override
    protected List<String> complete(CommandContext ctx) {
        return List.of();
    }
}
