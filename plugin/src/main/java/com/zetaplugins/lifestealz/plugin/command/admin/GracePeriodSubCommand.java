package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.command.PlayerEditor;
import com.zetaplugins.lifestealz.plugin.command.StoredNames;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.session.ParticipantFactory;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.command.CommandSender;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

/** The grace period is measured from the first join, so both actions move that. */
@Service
final class GracePeriodSubCommand implements SubCommand {
    private static final String USAGE = "/lifestealz graceperiod <player | + | *> <skip | reset>";

    private final CommandSupport support;
    private final PlayerEditor editor;
    private final StoredNames names;
    private final SettingsService settings;

    GracePeriodSubCommand(CommandSupport support, PlayerEditor editor, StoredNames names, SettingsService settings) {
        this.support = support;
        this.editor = editor;
        this.names = names;
        this.settings = settings;
    }

    @Override
    public String name() {
        return "graceperiod";
    }

    @Override
    public Permission permission() {
        return Permissions.GRACE_PERIOD;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        ArgumentList args = ctx.getArgs();
        PluginSettings current = settings.get();
        Instant now = Instant.now();

        switch (args.getString(2, "").toLowerCase(Locale.ROOT)) {
            case "skip" -> apply(ctx.getSender(), args.getArg(1), "gracePeriodSkipSuccess", record ->
                    ParticipantFactory.inGracePeriod(record, now, current)
                            ? record.withFirstJoin(now.minus(current.gracePeriodDuration()))
                            : record);
            case "reset" -> apply(ctx.getSender(), args.getArg(1), "gracePeriodResetSuccess", record ->
                    current.gracePeriodEnabled() ? record.withFirstJoin(now) : record);
            default -> throw new CommandUsageException(USAGE);
        }
    }

    private void apply(CommandSender sender, String target, String successKey, UnaryOperator<PlayerRecord> change) {
        support.whenDone(sender, editor.edit(target, change), result -> {
            if (!result.known()) {
                support.messages().send(sender, "noPlayerData", Map.of());
            } else if (result.changed().size() == 1) {
                support.messages().send(sender, successKey + "OnePlayer",
                        Map.of("%player%", result.changed().getFirst().name()));
            } else {
                support.messages().send(sender, successKey, Map.of("%playerCount%", result.changed().size()));
            }
        });
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        ArgumentList args = ctx.getArgs();
        return switch (args.size()) {
            case 2 -> names.complete(args.getArg(1), PlayerEditor.EVERYONE, PlayerEditor.ONLINE);
            case 3 -> List.of("skip", "reset");
            default -> List.of();
        };
    }
}
