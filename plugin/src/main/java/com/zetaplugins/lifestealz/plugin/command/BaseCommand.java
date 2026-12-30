package com.zetaplugins.lifestealz.plugin.command;

import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.PluginCommand;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandPermissionException;
import com.zetaplugins.zetacore.command.exception.CommandSenderMustBePlayerException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.permission.Permission;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;

/** Checks the permission and reports command errors in the configured language. */
public abstract class BaseCommand extends PluginCommand<JavaPlugin> {
    private final Permission permission;

    /** @param permission required to use the command, or null if anyone may */
    protected BaseCommand(JavaPlugin plugin, CommandSupport support, Permission permission) {
        super(plugin);
        this.permission = permission;
        registerExceptionHandler(CommandUsageException.class, (ctx, e) -> {
            support.messages().send(ctx.getSender(), "usageError",
                    Map.of("%usage%", MiniMessage.miniMessage().escapeTags(e.getUsage())));
            return true;
        });
        registerExceptionHandler(CommandPermissionException.class, (ctx, e) -> {
            support.messages().send(ctx.getSender(), "noPermissionError", Map.of());
            return true;
        });
        registerExceptionHandler(CommandSenderMustBePlayerException.class, (ctx, e) -> {
            support.messages().send(ctx.getSender(), "needToBePlayer", Map.of());
            return true;
        });
    }

    protected abstract void run(CommandContext ctx) throws CommandException;

    protected abstract List<String> complete(CommandContext ctx);

    @Override
    public final boolean execute(CommandContext ctx) throws CommandException {
        if (!isAllowed(ctx)) throw new CommandPermissionException(permission);
        run(ctx);
        return true;
    }

    @Override
    public final List<String> tabComplete(CommandContext ctx) {
        return isAllowed(ctx) ? complete(ctx) : List.of();
    }

    private boolean isAllowed(CommandContext ctx) {
        return permission == null || permission.has(ctx.getSender());
    }
}
