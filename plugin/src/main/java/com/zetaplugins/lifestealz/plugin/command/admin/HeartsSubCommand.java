package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.HeartAdjustment;
import com.zetaplugins.lifestealz.core.player.HeartAdjustment.Operation;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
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
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Service
final class HeartsSubCommand implements SubCommand {
    private static final String GET = "get";
    private static final String GET_USAGE = "/lifestealz hearts get <player>";
    private static final String USAGE = "/lifestealz hearts <add | set | remove | get> <player | + | *> [amount]";
    /** Far beyond what Minecraft supports; keeps the arithmetic from overflowing. */
    private static final int MAX_AMOUNT = 1_000_000;

    private final CommandSupport support;
    private final PlayerEditor editor;
    private final StoredNames names;
    private final StorageService storage;
    private final SettingsService settings;

    HeartsSubCommand(CommandSupport support, PlayerEditor editor, StoredNames names, StorageService storage,
                     SettingsService settings) {
        this.support = support;
        this.editor = editor;
        this.names = names;
        this.storage = storage;
        this.settings = settings;
    }

    @Override
    public String name() {
        return "hearts";
    }

    @Override
    public Permission permission() {
        return Permissions.SET_HEARTS;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        ArgumentList args = ctx.getArgs();
        String target = args.getArg(2);
        if (target == null) throw new CommandUsageException(USAGE);

        if (GET.equalsIgnoreCase(args.getArg(1))) {
            if (isBulk(target)) throw new CommandUsageException(GET_USAGE);
            get(ctx.getSender(), target);
            return;
        }

        Operation operation = args.getEnumIgnoreCase(1, Operation.class, null);
        int amount = args.getInt(3, -1);
        // "set 0" passes, to explain that it isn't possible
        if (operation == null || amount < (operation == Operation.SET ? 0 : 1) || amount > MAX_AMOUNT) {
            throw new CommandUsageException(USAGE);
        }
        adjust(ctx.getSender(), target, new HeartAdjustment(operation, Health.ofHearts(amount)));
    }

    private void get(CommandSender sender, String nameOrId) {
        support.whenDone(sender, storage.players().lookup(nameOrId), found -> {
            if (found.size() != 1) {
                support.sendNotFound(sender, found);
                return;
            }
            PlayerRecord player = found.getFirst();
            support.messages().send(sender, "getHearts",
                    Map.of("%player%", player.name(), "%amount%", player.maxHealth().hearts()));
        });
    }

    private void adjust(CommandSender sender, String target, HeartAdjustment adjustment) {
        Function<PlayerRecord, Optional<Health>> caps = caps();
        support.whenDone(sender, editor.edit(target, record ->
                adjustment.check(record.maxHealth(), caps.apply(record)).isPresent()
                        ? record
                        : record.withMaxHealth(adjustment.applyTo(record.maxHealth()))
        ), result -> {
            if (!result.known()) {
                support.sendNotFound(sender, result.ambiguous());
                return;
            }
            if (result.unchanged().isPresent()) {
                sendRejection(sender, adjustment, result.unchanged().get(), caps);
                return;
            }
            support.syncOnline(result.changed());
            sendSuccess(sender, adjustment, result.changed());
        });
    }

    /** Reads the permissions of online players now, as the adjustment may run off the server thread. */
    private Function<PlayerRecord, Optional<Health>> caps() {
        PluginSettings current = settings.get();
        if (!current.enforceMaxOnAdminCommands()) return record -> Optional.empty();
        Health configured = current.rules().hearts().max();
        Map<UUID, Health> online = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            online.put(player.getUniqueId(), ParticipantFactory.healthCap(player, configured));
        }
        return record -> Optional.of(online.getOrDefault(record.id(), configured));
    }

    private void sendRejection(CommandSender sender, HeartAdjustment adjustment, PlayerRecord player,
                               Function<PlayerRecord, Optional<Health>> caps) {
        Optional<Health> cap = caps.apply(player);
        adjustment.check(player.maxHealth(), cap).ifPresent(rejection -> {
            switch (rejection) {
                case NO_HEARTS_LEFT -> support.messages().send(sender, "connotSetHeartsBelowOrToZero", Map.of());
                case ABOVE_CAP -> support.messages().send(sender, "maxHeartLimitReached",
                        Map.of("%limit%", cap.orElseThrow().hearts()));
            }
        });
    }

    private void sendSuccess(CommandSender sender, HeartAdjustment adjustment, List<PlayerRecord> changed) {
        String key = switch (adjustment.operation()) {
            case ADD -> "addHeartsConfirm";
            case SET -> "setHeartsConfirm";
            case REMOVE -> "removeHeartsConfirm";
        };
        int amount = adjustment.amount().hearts();
        if (changed.size() == 1) {
            support.messages().send(sender, key + "Single",
                    Map.of("%player%", changed.getFirst().name(), "%amount%", amount));
        } else {
            support.messages().send(sender, key + "Multiple", Map.of("%pamount%", changed.size(), "%amount%", amount));
        }
    }

    private static boolean isBulk(String target) {
        return target.equals(PlayerEditor.ONLINE) || target.equals(PlayerEditor.EVERYONE);
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        ArgumentList args = ctx.getArgs();
        boolean get = GET.equalsIgnoreCase(args.getArg(1));
        return switch (args.size()) {
            case 2 -> List.of("add", "set", "remove", GET);
            case 3 -> get
                    ? names.complete(args.getArg(2))
                    : names.complete(args.getArg(2), PlayerEditor.EVERYONE, PlayerEditor.ONLINE);
            case 4 -> get ? List.of() : List.of("1", "5", "10");
            default -> List.of();
        };
    }
}
