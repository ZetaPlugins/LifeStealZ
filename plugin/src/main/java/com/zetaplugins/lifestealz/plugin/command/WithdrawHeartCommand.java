package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.death.MessageKeys;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.config.ItemSettings;
import com.zetaplugins.lifestealz.plugin.config.PluginSettings;
import com.zetaplugins.lifestealz.plugin.config.SettingsService;
import com.zetaplugins.lifestealz.plugin.item.ItemStacks;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import com.zetaplugins.lifestealz.plugin.session.EliminationEnforcer;
import com.zetaplugins.lifestealz.plugin.session.GracePeriods;
import com.zetaplugins.lifestealz.plugin.session.Inventories;
import com.zetaplugins.lifestealz.plugin.session.PlayerHealth;
import com.zetaplugins.lifestealz.plugin.webhook.Webhooks;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.annotation.Command;
import com.zetaplugins.zetacore.command.annotation.Description;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandSenderMustBePlayerException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Command("withdrawheart")
@Description("Turn your hearts into items")
public final class WithdrawHeartCommand extends BaseCommand {
    private static final String CONFIRM = "confirm";
    private static final String USAGE = "/withdrawheart [amount] [" + CONFIRM + "]";

    private final Messages messages;
    private final StorageService storage;
    private final SettingsService settings;
    private final GracePeriods gracePeriods;
    private final ItemStacks stacks;
    private final EliminationEnforcer enforcer;
    private final Webhooks webhooks;

    public WithdrawHeartCommand(JavaPlugin plugin, CommandSupport support, StorageService storage,
                                SettingsService settings, GracePeriods gracePeriods, ItemStacks stacks,
                                EliminationEnforcer enforcer, Webhooks webhooks) {
        super(plugin, support, Permissions.WITHDRAW);
        this.messages = support.messages();
        this.storage = storage;
        this.settings = settings;
        this.gracePeriods = gracePeriods;
        this.stacks = stacks;
        this.enforcer = enforcer;
        this.webhooks = webhooks;
    }

    @Override
    protected void run(CommandContext ctx) throws CommandException {
        Player player = ctx.getPlayerSender().orElseThrow(CommandSenderMustBePlayerException::new);
        int hearts = parseAmount(ctx.getArgs());
        boolean confirmed = CONFIRM.equalsIgnoreCase(ctx.getArgs().getArg(1));

        Optional<PlayerRecord> record = storage.players().session(player.getUniqueId());
        if (record.isEmpty()) return;
        PluginSettings current = settings.get();
        ItemSettings.Withdrawal withdrawal = current.items().withdrawal();
        if (!withdrawal.inGracePeriod() && gracePeriods.isActive(record.get(), Instant.now())) {
            messages.send(player, "gracePeriodWithdraw", Map.of());
            return;
        }

        switch (withdrawal.rules().check(record.get().maxHealth(), hearts)) {
            case LESS_THAN_ONE -> messages.send(player, "withdrawMin", Map.of());
            case TOO_FEW_REMAINING -> messages.send(player, "minWithdrawHearts",
                    Map.of("%min%", withdrawal.rules().minRemaining()));
            case ELIMINATION_FORBIDDEN -> messages.send(player, "noWithdraw", Map.of());
            case ELIMINATES -> {
                if (confirmed) {
                    eliminate(player, stacks.create(withdrawal.item()), hearts, current);
                } else {
                    messages.send(player, "noWithdraw", Map.of());
                    messages.send(player, "withdrawConfirmmsg", Map.of("%amount%", hearts));
                }
            }
            case ALLOWED -> withdraw(player, stacks.create(withdrawal.item()), hearts);
        }
    }

    private void withdraw(Player player, ItemStack item, int hearts) {
        if (!Inventories.hasSpaceFor(player, item, hearts)) {
            messages.send(player, "noInventorySpace", Map.of());
            return;
        }
        storage.players().update(player.getUniqueId(), r -> r.withMaxHealth(r.maxHealth().minus(Health.ofHearts(hearts))))
                .ifPresent(updated -> {
                    PlayerHealth.setMax(player, updated.maxHealth());
                    Inventories.give(player, item, hearts);
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 1, 1);
                });
    }

    /** The hearts are dropped with everything else, as the player can't use them anymore. */
    private void eliminate(Player player, ItemStack item, int hearts, PluginSettings current) {
        storage.players().update(player.getUniqueId(), r -> r.eliminated(Instant.now())).ifPresent(eliminated -> {
            Inventories.dropEverything(player);
            for (int left = hearts; left > 0; left -= item.getMaxStackSize()) {
                player.getWorld().dropItem(player.getLocation(), item.asQuantity(Math.min(left, item.getMaxStackSize())));
            }
            enforcer.sync(player, eliminated);
            if (current.rules().elimination().announce()) {
                messages.broadcast(MessageKeys.ELIMINATED_BY_NATURE, Map.of("%player%", player.getName()));
            }
            webhooks.eliminated(player.getName(), null);
        });
    }

    private static int parseAmount(ArgumentList args) throws CommandUsageException {
        if (!args.hasArg(0)) return 1;
        try {
            return Integer.parseInt(args.getArg(0));
        } catch (NumberFormatException e) {
            throw new CommandUsageException(USAGE);
        }
    }

    @Override
    protected List<String> complete(CommandContext ctx) {
        return ctx.getArgs().size() == 1 ? List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10") : List.of();
    }
}
