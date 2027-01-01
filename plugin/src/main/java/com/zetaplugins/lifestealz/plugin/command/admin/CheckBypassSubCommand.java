package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.ParticipantFactory;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
final class CheckBypassSubCommand implements SubCommand {
    private final ParticipantFactory participants;
    private final Messages messages;

    CheckBypassSubCommand(ParticipantFactory participants, Messages messages) {
        this.participants = participants;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "checkbypass";
    }

    @Override
    public Permission permission() {
        return Permissions.CHECK_BYPASS;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        if (!ctx.getArgs().hasArg(1)) throw new CommandUsageException("/lifestealz checkbypass <player>");
        // Permissions are only known for online players.
        Optional<Player> player = ctx.getPlayer(1);
        if (player.isEmpty()) {
            messages.send(ctx.getSender(), "playerNotFound", Map.of());
            return;
        }
        messages.send(ctx.getSender(), participants.hasBypass(player.get()) ? "bypassStatusActive" : "bypassStatusInactive",
                Map.of("%player%", player.get().getName()));
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        if (ctx.getArgs().size() != 2) return List.of();
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }
}
