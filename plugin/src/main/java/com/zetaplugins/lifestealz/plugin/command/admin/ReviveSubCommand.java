package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.player.RevivePolicy;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.command.PlayerEditor;
import com.zetaplugins.lifestealz.plugin.command.StoredNames;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandPermissionException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;

@Service
final class ReviveSubCommand implements SubCommand {
    private static final String BYPASS_LIMIT = "bypass";

    private final CommandSupport support;
    private final PlayerEditor editor;
    private final StoredNames names;
    private final StorageService storage;
    private final SettingsService settings;

    ReviveSubCommand(CommandSupport support, PlayerEditor editor, StoredNames names,
                     StorageService storage, SettingsService settings) {
        this.support = support;
        this.editor = editor;
        this.names = names;
        this.storage = storage;
        this.settings = settings;
    }

    @Override
    public String name() {
        return "revive";
    }

    @Override
    public Permission permission() {
        return Permissions.REVIVE;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        ArgumentList args = ctx.getArgs();
        String target = args.getArg(1);
        // Eliminated players may not be online, so "+" makes no sense here.
        if (target == null || target.equals(PlayerEditor.ONLINE)) {
            throw new CommandUsageException("/lifestealz revive <player | *> [" + BYPASS_LIMIT + "]");
        }

        RevivePolicy policy = settings.get().revivePolicy();
        if (BYPASS_LIMIT.equalsIgnoreCase(args.getArg(2))) {
            if (!Permissions.BYPASS_REVIVE_LIMIT.has(ctx.getSender())) {
                throw new CommandPermissionException(Permissions.BYPASS_REVIVE_LIMIT);
            }
            policy = RevivePolicy.unlimited(policy.reviveHealth());
        }

        if (target.equals(PlayerEditor.EVERYONE)) reviveAll(ctx.getSender(), policy);
        else reviveOne(ctx.getSender(), target, policy);
    }

    private void reviveAll(CommandSender sender, RevivePolicy policy) {
        support.whenDone(sender, storage.players().reviveAll(policy), result -> {
            support.syncOnline(result.revivedSessions());
            support.messages().send(sender, "massReviveSuccess", Map.of("%amount%", result.revived()));
        });
    }

    private void reviveOne(CommandSender sender, String name, RevivePolicy policy) {
        support.whenDone(sender, editor.edit(name, policy::apply), result -> {
            if (!result.known()) {
                support.messages().send(sender, "noPlayerData", Map.of());
                return;
            }
            if (result.unchanged().isPresent()) {
                PlayerRecord player = result.unchanged().get();
                if (player.isEliminated()) {
                    support.messages().send(sender, "reviveMaxReached", Map.of("%amount%", player.timesRevived()));
                } else {
                    support.messages().send(sender, "onlyReviveElimPlayers", Map.of());
                }
                return;
            }
            support.syncOnline(result.changed());
            support.messages().send(sender, "reviveSuccess", Map.of("%player%", result.changed().getFirst().name()));
            // TODO: revive webhook, once WebHookManager is ported
        });
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        ArgumentList args = ctx.getArgs();
        return switch (args.size()) {
            case 2 -> names.completeEliminated(args.getArg(1), PlayerEditor.EVERYONE);
            case 3 -> Permissions.BYPASS_REVIVE_LIMIT.has(ctx.getSender())
                    ? List.of(BYPASS_LIMIT) : List.of();
            default -> List.of();
        };
    }
}
