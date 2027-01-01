package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.DurationParser;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.lifestealz.plugin.command.PlayerEditor;
import com.zetaplugins.lifestealz.plugin.command.StoredNames;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.session.GracePeriods;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.command.CommandSender;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Manages players' personal grace periods and the global one. A personal grace period is measured from the first
 * join, so skipping and resetting it moves that.
 */
@Service
final class GracePeriodSubCommand implements SubCommand {
    private static final String USAGE = "/lifestealz graceperiod <player | + | *> <skip | reset>";
    private static final String GLOBAL_USAGE = "/lifestealz graceperiod global <start [duration, e.g. 1h30m] | stop | status>";
    /** Could also be a player's name, but the two have different actions. */
    private static final String GLOBAL = "global";

    private final CommandSupport support;
    private final PlayerEditor editor;
    private final StoredNames names;
    private final SettingsService settings;
    private final GracePeriods gracePeriods;

    GracePeriodSubCommand(CommandSupport support, PlayerEditor editor, StoredNames names, SettingsService settings,
                          GracePeriods gracePeriods) {
        this.support = support;
        this.editor = editor;
        this.names = names;
        this.settings = settings;
        this.gracePeriods = gracePeriods;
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
                    GracePeriods.personalLeft(record, now, current).isZero()
                            ? record
                            : record.withFirstJoin(now.minus(current.gracePeriodDuration())));
            case "reset" -> apply(ctx.getSender(), args.getArg(1), "gracePeriodResetSuccess", record ->
                    current.gracePeriodEnabled() ? record.withFirstJoin(now) : record);
            default -> {
                if (!GLOBAL.equalsIgnoreCase(args.getArg(1))) throw new CommandUsageException(USAGE);
                executeGlobal(ctx.getSender(), args);
            }
        }
    }

    private void executeGlobal(CommandSender sender, ArgumentList args) throws CommandException {
        switch (args.getString(2, "").toLowerCase(Locale.ROOT)) {
            case "start" -> {
                if (!args.hasArg(3)) {
                    gracePeriods.startGlobalUntilStopped();
                    return;
                }
                Optional<Duration> duration = args.size() == 4 ? DurationParser.parse(args.getArg(3)) : Optional.empty();
                gracePeriods.startGlobal(duration.orElseThrow(() -> new CommandUsageException(GLOBAL_USAGE)));
            }
            case "stop" -> {
                if (!gracePeriods.stopGlobal()) support.messages().send(sender, "globalGracePeriodInactive", Map.of());
            }
            case "status" -> {
                Duration left = gracePeriods.globalLeft(Instant.now());
                if (left.isZero()) {
                    support.messages().send(sender, "globalGracePeriodInactive", Map.of());
                } else if (gracePeriods.globalLastsUntilStopped()) {
                    support.messages().send(sender, "globalGracePeriodActiveUnlimited", Map.of());
                } else {
                    support.messages().send(sender, "globalGracePeriodActive", Map.of("%time%", left));
                }
            }
            default -> throw new CommandUsageException(GLOBAL_USAGE);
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
            case 2 -> names.complete(args.getArg(1), GLOBAL, PlayerEditor.EVERYONE, PlayerEditor.ONLINE);
            case 3 -> GLOBAL.equalsIgnoreCase(args.getArg(1)) ? List.of("start", "stop", "status") : List.of("skip", "reset");
            case 4 -> GLOBAL.equalsIgnoreCase(args.getArg(1)) && "start".equalsIgnoreCase(args.getArg(2))
                    ? List.of("30m", "1h", "1d") : List.of();
            default -> List.of();
        };
    }
}
