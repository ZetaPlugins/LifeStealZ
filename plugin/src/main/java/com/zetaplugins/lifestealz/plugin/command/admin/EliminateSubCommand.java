package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.core.death.MessageKeys;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.command.PlayerEditor;
import com.zetaplugins.lifestealz.plugin.command.StoredNames;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.session.Inventories;
import com.zetaplugins.lifestealz.plugin.webhook.Webhooks;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
final class EliminateSubCommand implements SubCommand {
    private final CommandSupport support;
    private final PlayerEditor editor;
    private final StoredNames names;
    private final SettingsService settings;
    private final Webhooks webhooks;

    EliminateSubCommand(CommandSupport support, PlayerEditor editor, StoredNames names,
                        SettingsService settings, Webhooks webhooks) {
        this.support = support;
        this.editor = editor;
        this.names = names;
        this.settings = settings;
        this.webhooks = webhooks;
    }

    @Override
    public String name() {
        return "eliminate";
    }

    @Override
    public Permission permission() {
        return Permissions.ELIMINATE;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        String target = ctx.getArgs().getArg(1);
        // Only single players: there is no undo for eliminating everyone by accident.
        if (target == null || target.equals(PlayerEditor.ONLINE) || target.equals(PlayerEditor.EVERYONE)) {
            throw new CommandUsageException("/lifestealz eliminate <player>");
        }

        CommandSender sender = ctx.getSender();
        LifestealSettings rules = settings.get().rules();
        boolean respawn = rules.elimination().mode() == EliminationMode.RESPAWN;

        support.whenDone(sender, editor.edit(target, record -> {
            if (record.isEliminated()) return record;
            return respawn ? record.withMaxHealth(rules.hearts().revive()) : record.eliminated(Instant.now());
        }), result -> {
            if (!result.known()) {
                support.sendNotFound(sender, result.ambiguous());
                return;
            }
            if (result.unchanged().isPresent()) {
                support.messages().send(sender, "alreadyEliminated",
                        Map.of("%player%", result.unchanged().get().name()));
                return;
            }

            PlayerRecord eliminated = result.changed().getFirst();
            Player player = Bukkit.getPlayer(eliminated.id());
            if (player != null) Inventories.dropEverything(player);
            support.syncOnline(result.changed());

            support.messages().send(sender, "eliminateSuccess", Map.of("%player%", eliminated.name()));
            if (rules.elimination().announce() && !respawn) {
                support.messages().broadcast(MessageKeys.ELIMINATED_BY_NATURE, Map.of("%player%", eliminated.name()));
            }
            if (!respawn) webhooks.eliminated(eliminated.name(), sender.getName());
        });
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        return ctx.getArgs().size() == 2 ? names.complete(ctx.getArgs().getArg(1)) : List.of();
    }
}
